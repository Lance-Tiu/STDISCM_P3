package ps3.media;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import javafx.application.Application; 
import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Consumer {
    private static final Logger logger = Logger.getLogger(Consumer.class.getName());

    private final int port = 50051; // Standard gRPC port
    private Server server;

    /**
     * Starts the gRPC server and registers the MediaUploadService.
     * @param consumerThreads The number of consumer threads (c).
     * @param maxQueueLength The maximum queue length (q).
     * @param model The shared data model for GUI updates.
     */
    public void start(int consumerThreads, int maxQueueLength, VideoUploadModel model) throws IOException {
        // 1. Setup the shared queue and file management logic
        // UploadManager will handle creating the 'uploaded_videos' directory
        UploadManager manager = new UploadManager(maxQueueLength);
        
        // 2. Build the gRPC Server
        logger.info("Starting gRPC server setup...");
        server = ServerBuilder.forPort(port)
            .addService(new MediaUploadService(manager, model))
            .executor(Executors.newFixedThreadPool(consumerThreads)) 
            .build()
            .start();

        logger.info("Server started, listening on " + port);
        logger.info("Max concurrent service threads (c): " + consumerThreads);
        logger.info("Max queue length (q): " + maxQueueLength);

        // 3. Add a shutdown hook for graceful termination
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            logger.info("*** Shutting down gRPC server due to JVM shutdown");
            try {
                Consumer.this.stop();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.log(Level.SEVERE, "Server shutdown interrupted", e);
            }
            logger.info("*** Server shut down");
        }));
    }

    /**
     * Stops the gRPC server gracefully.
     * This is called by the ConsumerGUI when the application is closed.
     */
    public void stop() throws InterruptedException { 
        if (server != null) {
            server.shutdown().awaitTermination(30, TimeUnit.SECONDS);
        }
    }

    /**
     * Awaits termination on the main thread, keeping the server running (if called).
     */
    public void blockUntilShutdown() throws InterruptedException {
        if (server != null) {
            server.awaitTermination();
        }
    }

    public static void main(String[] args) {
        int consumerThreads = 5; 
        int maxQueueLength = 50; 
        
        // --- 1. Argument Parsing ---
        // This logic parses command line arguments (if provided) to pre-fill the GUI fields.
        if (args.length >= 2) {
             try {
                // c is args[0], q is args[1]
                consumerThreads = Integer.parseInt(args[0]); 
                maxQueueLength = Integer.parseInt(args[1]);
                
                if (consumerThreads <= 0 || maxQueueLength <= 0) {
                     logger.log(Level.SEVERE, "Arguments c and q must be positive integers. Using defaults.");
                     consumerThreads = 5;
                     maxQueueLength = 50;
                }
                
             } catch (NumberFormatException e) {
                logger.log(Level.SEVERE, "Invalid input for c or q. Using defaults.", e);
             }
        } else {
             logger.warning("Missing command-line arguments for c and q. Using defaults: c=5, q=50.");
        }
        
        // --- 2. Start the Consumer GUI ---
        Application.launch(ConsumerGUI.class, String.valueOf(consumerThreads), String.valueOf(maxQueueLength));
        
    }
}