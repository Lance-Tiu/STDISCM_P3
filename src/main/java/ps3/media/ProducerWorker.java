    package ps3.media;

    import io.grpc.ManagedChannel;
    import io.grpc.ManagedChannelBuilder;
    import io.grpc.StatusRuntimeException;
    import io.grpc.stub.StreamObserver;
    import media.Media.ReserveReply;
    import media.Media.ReserveRequest;
    import media.Media.ReserveStatus;
    import media.Media.UploadChunk;
    import media.Media.UploadResponse;
    import media.MediaUploadGrpc;
    import media.MediaUploadGrpc.MediaUploadBlockingStub;
    import media.MediaUploadGrpc.MediaUploadStub;

    import java.io.IOException;
    import java.io.InputStream;
    import java.nio.file.Files;
    import java.nio.file.Path;
    import java.nio.file.Paths;
    import java.util.List;
    import java.util.function.Consumer; 
    import java.util.logging.Level;
    import java.util.logging.Logger;
    import java.util.stream.Collectors; 
    import java.util.stream.Stream; 

    public class ProducerWorker implements Runnable {
        private static final Logger logger = Logger.getLogger(ProducerWorker.class.getName());
        
        private final String consumerHost;
        private final int consumerPort;
        private final Path folderPath; 
        private final String producerId;
        private final Consumer<String> progressCallback;

        private final MediaUploadBlockingStub blockingStub;
        private final MediaUploadStub asyncStub;

        // Chunk size for streaming
        private static final int CHUNK_SIZE = 64 * 1024; 

        public ProducerWorker(String host, int port, String folderPathStr, String id, Consumer<String> callback) {
            this.consumerHost = host;
            this.consumerPort = port;
            this.folderPath = Paths.get(folderPathStr);
            this.producerId = id;
            this.progressCallback = callback;

            ManagedChannel channel = ManagedChannelBuilder.forAddress(host, port)
                    .usePlaintext()
                    .build();
            
            this.blockingStub = MediaUploadGrpc.newBlockingStub(channel);
            this.asyncStub = MediaUploadGrpc.newStub(channel);
        }

        @Override
        public void run() {
            if (!Files.exists(folderPath) || !Files.isDirectory(folderPath)) {
                logger.severe("Assigned folder not found or is not a directory: " + folderPath);
                return;
            }

            logger.info(producerId + " starting work from assigned folder: " + folderPath.toAbsolutePath());
            
            // 1. Collect all videos from the assigned folder
            List<Path> videosInFolder;
            try {
                videosInFolder = collectVideosFromFolder(this.folderPath);
            } catch (IOException e) {
                logger.log(Level.SEVERE, producerId + " failed to read files from folder: " + folderPath, e);
                return;
            }

            if (videosInFolder.isEmpty()) {
                logger.warning(producerId + " found no video files in " + folderPath.getFileName() + ". Exiting.");
                return;
            }
            
            logger.info(producerId + " found " + videosInFolder.size() + " videos to upload in its folder.");

            // 2. Cycle through all videos in the folder
            for (Path videoFilePath : videosInFolder) {
                String filename = videoFilePath.getFileName().toString();
                boolean reserved = false;
                
                while (!reserved) { 
                    if (tryReserveSlot(videoFilePath)) {
                        reserved = true;
                        streamVideoFile(videoFilePath);
                    } else {
                        // Reservation rejected. Wait for a slot to free up.
                        logger.warning(producerId + " Reservation rejected for: " + filename + ". Slot rejected. Waiting 1s...");
                        try {
                            // Wait for a slot to free up 
                            Thread.sleep(1000); 
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return; 
                        }
                    }
                }
            }
            logger.info(producerId + " finished processing all videos in folder. Worker thread exiting.");
        }
        
        private List<Path> collectVideosFromFolder(Path folderPath) throws IOException {
            try (Stream<Path> stream = Files.walk(folderPath, 1)) { 
                return stream
                    .filter(Files::isRegularFile)
                    .filter(p -> isVideoFile(p.getFileName().toString()))
                    .collect(Collectors.toList());
            }
        }
        
        private boolean isVideoFile(String filename) {
            String lowerCaseName = filename.toLowerCase();
            return lowerCaseName.endsWith(".mp4") || 
                lowerCaseName.endsWith(".mov") || 
                lowerCaseName.endsWith(".avi") ||
                lowerCaseName.endsWith(".mkv");
        }

        /**
         * Attempts to reserve an upload slot on the Consumer.
         * @param videoFilePath The path of the video file to be uploaded.
         * @return true if accepted, false if rejected.
         */
        private boolean tryReserveSlot(Path videoFilePath) {
            String filename = videoFilePath.getFileName().toString();
            long filesize;

            try {
                filesize = Files.size(videoFilePath);
            } catch (IOException e) {
                logger.log(Level.SEVERE, "Could not get file size: " + filename, e);
                return false;
            }

            ReserveRequest request = ReserveRequest.newBuilder()
                    .setFilename(filename)
                    .setFilesize(filesize)
                    .setProducerId(producerId)
                    .build();

            try {
                ReserveReply reply = blockingStub.reserveSlot(request);
                
                if (reply.getStatus() == ReserveStatus.ACCEPTED) {
                    logger.info("Slot reserved successfully. Consumer message: " + reply.getMessage());
                    return true;
                } else if (reply.getStatus() == ReserveStatus.FULL) {
                    logger.warning("Reservation rejected. Consumer queue is FULL. Message: " + reply.getMessage());
                    return false;
                } else {
                    logger.severe("Reservation failed with unknown status: " + reply.getStatus());
                    return false;
                }
            } catch (StatusRuntimeException e) {
                logger.log(Level.WARNING, "RPC failed: " + e.getStatus());
                return false;
            }
        }

        /**
         * Streams the video file chunk by chunk to the Consumer.
         * @param videoFilePath The path of the video file to be streamed.
         */
        private void streamVideoFile(Path videoFilePath) {
            final String filename = videoFilePath.getFileName().toString();
            long offset = 0;
            
            StreamObserver<UploadResponse> responseObserver = new StreamObserver<UploadResponse>() {
                @Override
                public void onNext(UploadResponse response) {
                    if (response.getOk()) {
                        logger.info("Upload finished successfully! Saved as: " + response.getSavedFilename());
                        progressCallback.accept(response.getSavedFilename());
                    } else {
                        logger.severe("Upload failed on Consumer side. Message: " + response.getMessage());
                    }
                }

                @Override
                public void onError(Throwable t) {
                    logger.log(Level.SEVERE, "Server-side error during streaming: " + t.getMessage(), t);
                }

                @Override
                public void onCompleted() {
                    logger.info("Server acknowledged stream completion for " + filename);
                }
            };

            StreamObserver<UploadChunk> requestObserver = asyncStub.uploadVideo(responseObserver);

            try (InputStream inputStream = Files.newInputStream(videoFilePath)) {
                byte[] buffer = new byte[CHUNK_SIZE];
                int bytesRead;

                while ((bytesRead = inputStream.read(buffer)) > 0) {
                    UploadChunk chunk = UploadChunk.newBuilder()
                            .setFilename(filename)
                            .setContent(com.google.protobuf.ByteString.copyFrom(buffer, 0, bytesRead))
                            .setOffset(offset)
                            .setIsMetadata(offset == 0) 
                            .build();

                    requestObserver.onNext(chunk);
                    offset += bytesRead;
                }

                requestObserver.onCompleted();
                
            } catch (IOException e) {
                logger.log(Level.SEVERE, "File reading error for " + filename, e);
                requestObserver.onError(e);
            } catch (StatusRuntimeException e) {
                logger.log(Level.WARNING, "RPC failed during streaming: " + e.getStatus());
                requestObserver.onError(e);
            }
        }
    }