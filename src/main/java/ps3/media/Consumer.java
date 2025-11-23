package ps3.media;

import io.grpc.Server;
import io.grpc.ServerBuilder;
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
     */
    public void start(int consumerThreads, int maxQueueLength) throws IOException {
        // 1. Setup the shared queue and file management logic
        // UploadManager handles the 'q' parameter (max queue length)
        UploadManager manager = new UploadManager(maxQueueLength);
        
        // TODO: (PHASE 3 INTEGRATION): Pass a reference to the ConsumerGUI instance 
        // or a shared data model here so the service can update the UI upon file completion.

        // 2. Build the gRPC Server
        logger.info("Starting gRPC server setup...");
        server = ServerBuilder.forPort(port)
            // Register the service implementation
            .addService(new MediaUploadService(manager))
            // Use a fixed thread pool for service execution, capped by 'c' parameter
            .executor(Executors.newFixedThreadPool(consumerThreads)) 
            .build()
            .start();

        logger.info("Server started, listening on " + port);
        logger.info("Max concurrent service threads (c): " + consumerThreads);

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
     */
    private void stop() throws InterruptedException {
        if (server != null) {
            server.shutdown().awaitTermination(30, TimeUnit.SECONDS);
        }
    }

    /**
     * Awaits termination on the main thread, keeping the server running.
     */
    public void blockUntilShutdown() throws InterruptedException {
        if (server != null) {
            server.awaitTermination();
        }
    }

    public static void main(String[] args) {
        // --- TEMPORARILY HARDCODED VALUES FOR TESTING ---
        int consumerThreads = 2; 
        int maxQueueLength = 3; 
        
        // --- 2. Start the Consumer ---
        Consumer consumer = new Consumer();
        try {
            consumer.start(consumerThreads, maxQueueLength);
            
            // This must be the LAST line before the shutdown handler takes over
            consumer.blockUntilShutdown();
            
        } catch (IOException e) {
            // ... (rest of the catch blocks remain the same)
        } catch (InterruptedException e) {
            // ... (rest of the catch blocks remain the same)
        }
    }
    /* public static void main(String[] args) {
        // Default values for c and q (must be replaced by command-line parsing)
        int consumerThreads = 5; 
        int maxQueueLength = 50; 

        // --- 1. Argument Parsing (TBD) ---
        // TODO: Implement proper argument parsing for c and q from String[] args
        if (args.length >= 2) {
             try {
                consumerThreads = Integer.parseInt(args[0]); // assuming c is first arg
                maxQueueLength = Integer.parseInt(args[1]); // assuming q is second arg
             } catch (NumberFormatException e) {
                logger.log(Level.SEVERE, "Invalid input for c or q. Using defaults.", e);
             }
        }
        
        // --- 2. Start the Consumer ---
        Consumer consumer = new Consumer();
        try {
            consumer.start(consumerThreads, maxQueueLength);
            
            // TODO: (PHASE 3 INTEGRATION): Launch the ConsumerGUI JavaFX application here
            // e.g., Application.launch(ConsumerGUI.class, args);
            
            consumer.blockUntilShutdown();
        } catch (IOException e) {
            logger.log(Level.SEVERE, "Could not start gRPC server.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.log(Level.INFO, "Server interrupted and shut down.", e);
        }
    } */
}