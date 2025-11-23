package ps3.media;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.util.logging.Logger;

/**
 * Shared data model used to synchronize updates from the gRPC service thread 
 * (backend) to the JavaFX GUI thread (frontend).
 */
public class VideoUploadModel {
    private static final Logger logger = Logger.getLogger(VideoUploadModel.class.getName());

    private final ObservableList<String> uploadedVideos;

    public VideoUploadModel() {
        this.uploadedVideos = FXCollections.observableArrayList();
    }

    /**
     * Called by the MediaUploadService (a gRPC worker thread) to add a new video 
     * to the list after a successful upload.
     * * Uses Platform.runLater to ensure the ObservableList is modified safely 
     * on the JavaFX Application Thread.
     * @param filename The name of the video file saved.
     */
    public void addUploadedVideo(String filename) {
        Platform.runLater(() -> {
            uploadedVideos.add(filename);
            logger.info("GUI Model updated with new video: " + filename);
        });
    }

    public ObservableList<String> getUploadedVideos() {
        return uploadedVideos;
    }
}