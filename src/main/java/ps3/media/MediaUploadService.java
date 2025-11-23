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

    public MediaUploadService(UploadManager manager) {
        this.manager = manager;
    }

    // 1. ReserveSlot RPC

    /**
     * Implements the UNARY ReserveSlot RPC.
     * Checks capacity and returns ACCEPTED or FULL status (Bonus 1).
     */
    @Override
    public void reserveSlot(ReserveRequest request, StreamObserver<ReserveReply> responseObserver) {
        String filename = request.getFilename();

        ReserveReply reply;
        if (manager.tryReserveSlot(filename)) {
            logger.info("Slot reserved for: " + filename);
            reply = ReserveReply.newBuilder()
                    .setStatus(ReserveStatus.ACCEPTED) // Slot accepted
                    .setMessage("Upload slot reserved.")
                    .build();
        } else {
            logger.warning("Queue FULL. Rejecting reservation for: " + filename);
            reply = ReserveReply.newBuilder()
                    .setStatus(ReserveStatus.FULL) // Bonus 1: Queue full
                    .setMessage("Queue is full. Please try again later.")
                    .build();
        }

        responseObserver.onNext(reply);
        responseObserver.onCompleted();
    }

    // 2. UploadVideo RPC (CLIENT STREAMING)

    /**
     * Implements the CLIENT STREAMING UploadVideo RPC.
     * The server receives a stream of chunks from the client.
     */
    @Override
    public StreamObserver<UploadChunk> uploadVideo(StreamObserver<UploadResponse> responseObserver) {
        // The server returns a StreamObserver that processes the chunks sent by the client.
        return new StreamObserver<UploadChunk>() {
            private String filename = null;
            private Path filePath = null;
            private OutputStream writer = null;
            private boolean success = false;

            @Override
            public void onNext(UploadChunk chunk) {
                if (filename == null) {
                    // First chunk initialization
                    filename = chunk.getFilename();
                    filePath = manager.getSavePath().resolve(filename);
                    try {
                        // Use StandardOpenOption.CREATE to create the file and WRITE to write data.
                        Files.createDirectories(manager.getSavePath());
                        // Note: For simplicity, we are writing in the order received. 
                        // Real-world streaming might require RandomAccessFile for offset writes.
                        writer = Files.newOutputStream(filePath, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                        logger.info("Starting file stream for: " + filename);
                    } catch (IOException e) {
                        onError(e);
                        return;
                    }
                }
                
                // Write the chunk content
                try {
                    writer.write(chunk.getContent().toByteArray());
                } catch (IOException e) {
                    onError(e);
                }
            }

            @Override
            public void onError(Throwable t) {
                logger.warning("Upload failed for " + filename + ": " + t.getMessage());
                // Clean up: free the queue slot and close the file writer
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
                // Client has finished sending all chunks.
                try {
                    if (writer != null) writer.close();
                    success = true;
                    // Free the queue slot after successful upload
                    manager.freeSlot(filename); 
                    // TODO: (PHASE 3 INTEGRATION) Notify the ConsumerGUI that the file is ready to display.

                    logger.info("Upload completed successfully for: " + filename);
                } catch (IOException e) {
                    logger.severe("Error closing file writer for: " + filename + ": " + e.getMessage());
                    success = false;
                }

                // Send final response to the client (Producer)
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