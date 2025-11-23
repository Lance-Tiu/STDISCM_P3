package ps3.media;

import media.Media.ReserveReply;
import media.Media.ReserveRequest;
import media.Media.ReserveStatus;
import media.Media.UploadChunk;
import media.Media.UploadResponse;
import media.MediaUploadGrpc.MediaUploadImplBase;

import io.grpc.stub.StreamObserver;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.logging.Logger;

public class MediaUploadService extends MediaUploadImplBase {
    private static final Logger logger = Logger.getLogger(MediaUploadService.class.getName());
    private final UploadManager manager;
    private final VideoUploadModel model; // NEW: Reference to the shared model

    // Constructor updated to accept the VideoUploadModel
    public MediaUploadService(UploadManager manager, VideoUploadModel model) {
        this.manager = manager;
        this.model = model;
    }

    // =========================================================================
    // 1. ReserveSlot RPC (UNARY) - No change in logic
    // =========================================================================

    @Override
    public void reserveSlot(ReserveRequest request, StreamObserver<ReserveReply> responseObserver) {
        String filename = request.getFilename();

        ReserveReply reply;
        if (manager.tryReserveSlot(filename)) {
            logger.info("Slot reserved for: " + filename);
            reply = ReserveReply.newBuilder()
                    .setStatus(ReserveStatus.ACCEPTED)
                    .setMessage("Upload slot reserved.")
                    .build();
        } else {
            logger.warning("Queue FULL. Rejecting reservation for: " + filename);
            reply = ReserveReply.newBuilder()
                    .setStatus(ReserveStatus.FULL)
                    .setMessage("Queue is full. Please try again later.")
                    .build();
        }

        responseObserver.onNext(reply);
        responseObserver.onCompleted();
    }

    // =========================================================================
    // 2. UploadVideo RPC (CLIENT STREAMING) - Model integration in onCompleted
    // =========================================================================

    @Override
    public StreamObserver<UploadChunk> uploadVideo(StreamObserver<UploadResponse> responseObserver) {
        return new StreamObserver<UploadChunk>() {
            private String filename = null;
            private Path filePath = null;
            private OutputStream writer = null;
            private boolean success = false;

            @Override
            public void onNext(UploadChunk chunk) {
                if (filename == null) {
                    filename = chunk.getFilename();
                    filePath = manager.getSavePath().resolve(filename);
                    try {
                        Files.createDirectories(manager.getSavePath());
                        writer = Files.newOutputStream(filePath, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                        logger.info("Starting file stream for: " + filename);
                    } catch (IOException e) {
                        onError(e);
                        return;
                    }
                }
                
                try {
                    writer.write(chunk.getContent().toByteArray());
                } catch (IOException e) {
                    onError(e);
                }
            }

            @Override
            public void onError(Throwable t) {
                logger.warning("Upload failed for " + filename + ": " + t.getMessage());
                manager.freeSlot(filename); 
                try { if (writer != null) writer.close(); } catch (IOException ignore) {}
                
                responseObserver.onNext(UploadResponse.newBuilder()
                    .setOk(false)
                    .setMessage("Upload failed: " + t.getMessage())
                    .build());
                responseObserver.onCompleted();
            }

            @Override
            public void onCompleted() {
                try {
                    if (writer != null) writer.close();
                    success = true;
                    manager.freeSlot(filename); 
                    
                    // --- NEW: PHASE 3 INTEGRATION ---
                    // Notify the shared model to update the GUI list
                    model.addUploadedVideo(filename);
                    
                    logger.info("Upload completed successfully for: " + filename);
                } catch (IOException e) {
                    logger.severe("Error closing file writer for: " + filename + ": " + e.getMessage());
                    success = false;
                }

                UploadResponse response = UploadResponse.newBuilder()
                        .setOk(success)
                        .setSavedFilename(filename)
                        .setMessage(success ? "Upload successful." : "Upload completed with file close error.")
                        .build();
                
                responseObserver.onNext(response);
                responseObserver.onCompleted();
            }
        };
    }
}