package ps3.media;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Producer {
    private static final Logger logger = Logger.getLogger(Producer.class.getName());

    // Consumer (Server) details
    private final String consumerHost = "localhost"; // Assuming Consumer runs locally for testing
    private final int consumerPort = 50051;

    // Base directory where video folders are located
    private static final String BASE_VIDEO_DIR = "videos"; 

    /**
     * Starts the producer application by launching producer worker threads.
     * @param numProducers The number of producer threads to launch (p).
     */
    public void start(int numProducers) {
        logger.info("Starting Producer application with " + numProducers + " worker threads (p).");

        // The list of threads we launch
        List<Thread> workerThreads = new ArrayList<>();
        
        // Loop 'p' times to launch 'p' threads
        for (int i = 1; i <= numProducers; i++) {
            String producerId = "Producer-" + i;
            String videoFolderName = BASE_VIDEO_DIR + "/" + producerId;
            
            // NOTE: For simplicity, we are assuming ONE video file exists inside the folder 
            // and we grab the first one found. In a real scenario, you'd iterate/queue files here.
            File videoFile = findVideoFile(videoFolderName);

            if (videoFile != null) {
                // 1. Create the ProducerWorker instance
                ProducerWorker worker = new ProducerWorker(
                    consumerHost, 
                    consumerPort, 
                    videoFile.getAbsolutePath(), 
                    producerId
                );

                // 2. Create and start the Thread
                Thread thread = new Thread(worker, producerId + "-Thread");
                workerThreads.add(thread);
                thread.start();
                logger.info(producerId + " thread started, monitoring folder: " + videoFolderName);
            } else {
                logger.severe("Could not find a video file in the required folder: " + videoFolderName);
            }
        }
        
        // Wait for all worker threads to finish before exiting Producer application
        for (Thread thread : workerThreads) {
            try {
                thread.join();
            } catch (InterruptedException e) {
                logger.log(Level.WARNING, "Main producer thread interrupted while waiting for workers.", e);
                Thread.currentThread().interrupt();
            }
        }

        logger.info("All producer workers finished their uploads. Producer application exiting.");
    }

    /**
     * Utility method to find the first file with a common video extension in a directory.
     * @param folderPath The path to the producer's specific video folder.
     * @return The first video File found, or null.
     */
    private File findVideoFile(String folderPath) {
        File folder = new File(folderPath);
        if (!folder.exists() || !folder.isDirectory()) {
            logger.warning("Producer folder not found: " + folderPath);
            return null;
        }

        File[] files = folder.listFiles((dir, name) -> {
            // Simple check for common video extensions (adjust as needed)
            return name.toLowerCase().endsWith(".mp4") || 
                   name.toLowerCase().endsWith(".mov") || 
                   name.toLowerCase().endsWith(".avi");
        });

        if (files != null && files.length > 0) {
            return files[0];
        }
        return null;
    }

    public static void main(String[] args) {
        int numProducers = 3; // Default value

        // --- 1. Argument Parsing ---
        // TODO: Implement proper argument parsing for 'p' from String[] args
        if (args.length >= 1) {
             try {
                numProducers = Integer.parseInt(args[0]); // assuming p is the first arg
             } catch (NumberFormatException e) {
                logger.log(Level.SEVERE, "Invalid input for p. Using default of 3.", e);
             }
        }

        // --- 2. Start the Producers ---
        new Producer().start(numProducers);
    }
}