package ps3.media;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.logging.Logger;

public class UploadManager {
    private static final Logger logger = Logger.getLogger(UploadManager.class.getName());

    private final BlockingQueue<String> uploadQueue;
    private final int MAX_QUEUE_LENGTH;
    
    private static final String SAVE_DIRECTORY = "uploaded_videos";
    private final Path savePath; 

    public UploadManager(int maxQueueLength) throws IOException {
        this.MAX_QUEUE_LENGTH = maxQueueLength;
        // The queue size is fixed upon creation
        this.uploadQueue = new ArrayBlockingQueue<>(maxQueueLength);
        
        // Initialize the save path
        this.savePath = Paths.get(SAVE_DIRECTORY);

        // To ensure directory path exists
        createSaveDirectory();
    }
    
    /**
     * Attempts to reserve an upload slot if filename doesn't exceed max queue length.
     * @return true if reservation accepted, false if queue is full.
     */
    public boolean tryReserveSlot(String filename) {
        // offer() is non-blocking and returns false if the queue is full,
        // implementing the leaky bucket logic.
        boolean accepted = uploadQueue.offer(filename);
        if (accepted) {
            logger.info("Slot reserved for: " + filename + ". Current queue size: " + uploadQueue.size());
        }
        return accepted;
    }
    
    /**
     * Removes the filename from the queue, freeing up a slot.
     * @param filename The name of the file to remove.
     */
    public void freeSlot(String filename) {
        boolean removed = uploadQueue.remove(filename);
        if (removed) {
            logger.info("Slot freed for: " + filename + ". Current queue size: " + uploadQueue.size());
        } else {
            logger.warning("Attempted to free slot for unqueued file: " + filename);
        }
    }

    /**
     * Creates the save directory if it doesn't exist.
     */
    private void createSaveDirectory() throws IOException {
        if (!Files.exists(savePath)) {
            Files.createDirectories(savePath);
            logger.info("Created save directory: " + savePath.toAbsolutePath());
        } else {
            logger.info("Save directory already exists: " + savePath.toAbsolutePath());
        }
    }
    
    /**
     * Getter for the save directory Path.
     */
    public Path getSavePath() {
        return savePath;
    }
}