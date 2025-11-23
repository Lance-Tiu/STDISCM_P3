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
import java.util.logging.Level;
import java.util.logging.Logger;

public class ProducerWorker implements Runnable {
    private static final Logger logger = Logger.getLogger(ProducerWorker.class.getName());
    
    // Configuration details
    private final String consumerHost;
    private final int consumerPort;
    private final Path videoFilePath;
    private final String producerId;

    // gRPC Stubs
    private final MediaUploadBlockingStub blockingStub;
    private final MediaUploadStub asyncStub;

    // Chunk size for streaming (e.g., 64KB)
    private static final int CHUNK_SIZE = 64 * 1024; 

    public ProducerWorker(String host, int port, String filePath, String id) {
        this.consumerHost = host;
        this.consumerPort = port;
        this.videoFilePath = Paths.get(filePath);
        this.producerId = id;

        // Initialize gRPC Channel and Stubs (Insecure for simple local testing)
        ManagedChannel channel = ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .build();
        
        this.blockingStub = MediaUploadGrpc.newBlockingStub(channel);
        this.asyncStub = MediaUploadGrpc.newStub(channel);
    }

    @Override
    public void run() {
        if (!Files.exists(videoFilePath)) {
            logger.severe("Video file not found: " + videoFilePath);
            return;
        }

        logger.info("Producer " + producerId + " starting upload for: " + videoFilePath.getFileName());

        // 1. Reserve Slot
        if (!tryReserveSlot()) {
            // Reservation failed (queue full or other issue)
            return;
        }

        // 2. Stream Video
        streamVideoFile();
    }

    /**
     * Attempts to reserve an upload slot on the Consumer.
     * Handles Bonus 1: Queue full notification.
     * @return true if accepted, false if rejected.
     */
    private boolean tryReserveSlot() {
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
            // Use the blocking stub for the simple Unary call
            ReserveReply reply = blockingStub.reserveSlot(request);
            
            if (reply.getStatus() == ReserveStatus.ACCEPTED) {
                logger.info("Slot reserved successfully. Consumer message: " + reply.getMessage());
                return true;
            } else if (reply.getStatus() == ReserveStatus.FULL) {
                logger.warning("Reservation rejected. Consumer queue is FULL. Message: " + reply.getMessage());
                // Implement retry logic here if needed (not required by specs, but practical)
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
     */
    private void streamVideoFile() {
        final String filename = videoFilePath.getFileName().toString();
        long offset = 0;
        
        // This StreamObserver processes the response from the server (UploadResponse)
        StreamObserver<UploadResponse> responseObserver = new StreamObserver<UploadResponse>() {
            @Override
            public void onNext(UploadResponse response) {
                if (response.getOk()) {
                    logger.info("Upload finished successfully! Saved as: " + response.getSavedFilename());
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
                // Channel shutdown should be handled by ProducerMain, but this worker is done.
            }
        };

        // This StreamObserver is what we use to send chunks to the server
        StreamObserver<UploadChunk> requestObserver = asyncStub.uploadVideo(responseObserver);

        try (InputStream inputStream = Files.newInputStream(videoFilePath)) {
            byte[] buffer = new byte[CHUNK_SIZE];
            int bytesRead;

            while ((bytesRead = inputStream.read(buffer)) > 0) {
                // Build the chunk message
                UploadChunk chunk = UploadChunk.newBuilder()
                        .setFilename(filename)
                        .setContent(com.google.protobuf.ByteString.copyFrom(buffer, 0, bytesRead))
                        .setOffset(offset)
                        // is_metadata is mostly redundant here, but can be used for initial signaling.
                        .setIsMetadata(offset == 0) 
                        .build();

                requestObserver.onNext(chunk);
                offset += bytesRead;
            }

            // Once all chunks are sent, signal completion to the server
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