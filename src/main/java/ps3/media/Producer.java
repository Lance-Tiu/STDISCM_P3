package ps3.media;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Producer {
    private static final Logger logger = Logger.getLogger(Producer.class.getName());

    private final String consumerHost = "localhost";
    private final int consumerPort = 50051;
    
    private List<Thread> workerThreads = new ArrayList<>(); 

    /**
     * Starts the producer application by launching worker threads, each assigned a separate folder.
     * @param numProducers The number of producer threads to launch (p).
     * @param producerFolderPaths The list of P folder paths to process (NEW).
     * @param callback The callback function to update the GUI (NEW).
     */
    public void start(int numProducers, List<Path> producerFolderPaths, Consumer<String> callback) {
        logger.info("Starting Producer application with " + numProducers + " worker threads, each assigned a folder.");
        
        // 1. Check for consistency between requested workers and provided folders
        if (producerFolderPaths.size() != numProducers) {
            logger.severe("Mismatch: Requested P=" + numProducers + " but " + producerFolderPaths.size() + " folders were provided. Using " + producerFolderPaths.size() + " workers.");
        }
        
        int actualWorkers = producerFolderPaths.size();
        
        // 2. Launch workers, assigning one FOLDER PATH to each worker
        for (int i = 0; i < actualWorkers; i++) {
            Path folderPath = producerFolderPaths.get(i);
            String producerId = "Producer-" + (i + 1);

            // Create the ProducerWorker instance, passing the folder path and the callback
            ProducerWorker worker = new ProducerWorker(
                consumerHost, 
                consumerPort, 
                folderPath.toString(), 
                producerId,
                callback 
            );

            // Create and start the Thread
            Thread thread = new Thread(worker, producerId + "-Thread");
            workerThreads.add(thread);
            thread.start();
            logger.info("Launched " + producerId + " assigned to folder: " + folderPath.getFileName());
        }
        
        // 3. Wait for all worker threads to finish
        for (Thread thread : workerThreads) {
            try {
                thread.join(); 
            } catch (InterruptedException e) {
                logger.log(Level.WARNING, "Main producer thread interrupted while waiting for workers.", e);
                Thread.currentThread().interrupt();
            }
        }

        logger.info("All producer workers finished processing their assigned folders. Producer application exiting.");
    }
    
    /**
     * Provides a clean shutdown mechanism (called by GUI on exit).
     */
    public void shutdown() {
        if (workerThreads != null) {
            for (Thread thread : workerThreads) {
                if (thread.isAlive()) {
                    thread.interrupt();
                }
            }
            logger.info("Producer threads interrupted for shutdown.");
        }
    }

    public static void main(String[] args) {
    }
}