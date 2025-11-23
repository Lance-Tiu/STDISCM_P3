package ps3.media;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ConsumerGUI extends Application {
    private static final Logger logger = Logger.getLogger(ConsumerGUI.class.getName());
    private static final String VIDEO_DIR = "uploaded_videos" + File.separator;

    private Consumer serverManager;
    private Thread serverThread;
    private VideoUploadModel model;
    private Stage primaryStage;
    
    private BorderPane root;
    private StackPane mainContentArea;
    private MediaPlayer currentMediaPlayer;
    
    private TextField cInput = new TextField("2");
    private TextField qInput = new TextField("3");
    private Button startButton = new Button("Start gRPC Server");
    private Label statusLabel = new Label("Status: Not Running");
    
    // --- Start Method ---
    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        model = new VideoUploadModel();
        
        VBox configPanel = createConfigPanel();
        
        mainContentArea = new StackPane();
        mainContentArea.getChildren().add(createGridView());
        
        root = new BorderPane();
        root.setTop(configPanel);
        root.setCenter(mainContentArea);
        root.setPadding(new Insets(10));

        Scene scene = new Scene(root, 800, 600);
        primaryStage.setTitle("Consumer (Media Upload Service)");
        primaryStage.setScene(scene);
        primaryStage.show();
        
        primaryStage.setOnCloseRequest(e -> shutdownServer());
        
        Parameters params = getParameters();
        if (params.getRaw().size() >= 2) {
            cInput.setText(params.getRaw().get(0));
            qInput.setText(params.getRaw().get(1));
        }
    }
    

    /**
     * Creates the main grid view (YouTube style) for uploaded videos.
     */
    private ScrollPane createGridView() {
        TilePane tilePane = new TilePane();
        tilePane.setPadding(new Insets(10));
        tilePane.setHgap(15);
        tilePane.setVgap(15);
        tilePane.setPrefColumns(3); 
        tilePane.setPrefRows(3); 
        
        model.getUploadedVideos().addListener((javafx.collections.ListChangeListener.Change<? extends String> c) -> {
            while (c.next()) {
                if (c.wasAdded()) {
                    c.getAddedSubList().forEach(filename -> {
                        Platform.runLater(() -> tilePane.getChildren().add(new VideoTile(filename)));
                    });
                }
            }
        });
        
        model.getUploadedVideos().forEach(filename -> tilePane.getChildren().add(new VideoTile(filename)));

        ScrollPane scrollPane = new ScrollPane(tilePane);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent;");
        return scrollPane;
    }

    /**
     * Switches the main content to the full video player view.
     */
    private void switchToFullPlayer(String filename) {
        // 1. Stop any currently playing media (e.g., a preview)
        stopAndDisposeCurrentMedia();
        
        // 2. Create the new view
        VBox fullPlayerView = createFullPlayerView(filename);
        
        // 3. Swap the content
        mainContentArea.getChildren().clear();
        mainContentArea.getChildren().add(fullPlayerView);
        
        // 4. Start full playback
        displayVideo(filename, (VBox) fullPlayerView.getChildren().get(1), false); 
    }
    
    /**
     * Creates the view with the large player and a back button.
     */
    private VBox createFullPlayerView(String filename) {
        Button backButton = new Button("⬅ Back to Videos");
        backButton.setOnAction(e -> switchToGridView());
        
        Label titleLabel = new Label("Playing: " + filename);
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        VBox mediaContainer = new VBox();
        mediaContainer.setAlignment(Pos.CENTER);
        mediaContainer.setPrefHeight(Region.USE_COMPUTED_SIZE);
        VBox.setVgrow(mediaContainer, Priority.ALWAYS); 

        HBox topBar = new HBox(10, backButton, titleLabel);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(10));
        
        VBox view = new VBox(10, topBar, mediaContainer);
        view.setPadding(new Insets(10));
        return view;
    }

    /**
     * Switches the main content back to the video grid.
     */
    private void switchToGridView() {
        stopAndDisposeCurrentMedia();
        mainContentArea.getChildren().clear();
        mainContentArea.getChildren().add(createGridView());
    }


    /**
     * Disposes of the current MediaPlayer instance to free resources.
     */
    private void stopAndDisposeCurrentMedia() {
        if (currentMediaPlayer != null) {
            currentMediaPlayer.stop();
            currentMediaPlayer.dispose();
            currentMediaPlayer = null;
        }
    }

    /**
     * Initializes and plays the video in a specific container.
     * @param filename The name of the video file.
     * @param container The VBox where the MediaView should be placed.
     * @param isPreview True for 10s looping preview, False for full playback.
     */
    private void displayVideo(String filename, VBox container, boolean isPreview) {
        File file = new File(VIDEO_DIR + filename);
        
        if (!file.exists()) {
            logger.warning("Video not found: " + file.getAbsolutePath());
            return;
        }

        stopAndDisposeCurrentMedia();
        container.getChildren().clear();

        try {
            Media media = new Media(file.toURI().toString());
            MediaPlayer player = new MediaPlayer(media);
            currentMediaPlayer = player; 
            
            MediaView view = new MediaView(player);
            
            if (isPreview) {
                view.setFitWidth(200); 
                player.setVolume(0.0);
            } else {
                view.setFitWidth(750);
                player.setVolume(1.0); 
            }
            view.setPreserveRatio(true);
            
            player.setOnReady(() -> {
                container.getChildren().add(view);
                player.play();

                if (isPreview) {
                    player.setCycleCount(MediaPlayer.INDEFINITE); 
                    
                    player.currentTimeProperty().addListener((obs, oldTime, newTime) -> {
                        if (newTime.toSeconds() >= 10) { 
                            player.seek(Duration.ZERO);
                        }
                    });
                } else {
                    player.setCycleCount(1); 
                    player.setOnEndOfMedia(() -> {
                        logger.info("Full playback finished for: " + filename);

                    });
                }
            });

            player.setOnError(() -> logger.log(Level.SEVERE, "Error playing media: " + player.getError()));
            
        } catch (Exception e) {
            logger.log(Level.SEVERE, "Error initializing media player.", e);
        }
    }


    /**
     * A custom VBox component to represent a video thumbnail, handling
     * the hover (preview) and click (full playback) actions.
     */
    private class VideoTile extends VBox {
        private final String filename;
        private final VBox mediaContainer;
        private MediaPlayer tileMediaPlayer = null; 

        public VideoTile(String filename) {
            this.filename = filename;
            this.setPrefSize(220, 150);
            this.setAlignment(Pos.CENTER);
            this.setStyle("-fx-border-color: lightgray; -fx-border-width: 1; -fx-background-color: black; -fx-cursor: hand;");

            Label placeholder = new Label(filename + "\n(Hover for Preview)");
            placeholder.setStyle("-fx-text-fill: white; -fx-padding: 10;");
            
            mediaContainer = new VBox(placeholder);
            mediaContainer.setAlignment(Pos.CENTER);
            mediaContainer.setPrefSize(220, 150);
            
            this.getChildren().add(mediaContainer);
            
            setupEventHandlers();
        }
        
        private void setupEventHandlers() {
            // 1. HOVER (Mouse Entered) - Start 10-second preview
            this.setOnMouseEntered(e -> {
                if (currentMediaPlayer == null || currentMediaPlayer != tileMediaPlayer) { 
                    startPreview();
                }
            });

            // 2. HOVER (Mouse Exited) - Stop preview
            this.setOnMouseExited(e -> stopPreview());

            // 3. CLICK - Switch to full player view
            this.setOnMouseClicked(e -> {
                stopPreview(); 
                switchToFullPlayer(filename);
            });
        }
        
        private void startPreview() {
            File file = new File(VIDEO_DIR + filename);
            if (!file.exists()) return;

            mediaContainer.getChildren().clear();

            try {
                Media media = new Media(file.toURI().toString());
                tileMediaPlayer = new MediaPlayer(media);
                
                MediaView view = new MediaView(tileMediaPlayer);
                view.setFitWidth(220);
                view.setPreserveRatio(true);
                
                tileMediaPlayer.setVolume(0.0);
                tileMediaPlayer.setCycleCount(MediaPlayer.INDEFINITE); 
                

                tileMediaPlayer.currentTimeProperty().addListener((obs, oldTime, newTime) -> {
                    if (newTime.toSeconds() >= 10) { 
                        tileMediaPlayer.seek(Duration.ZERO);
                    }
                });
                
                tileMediaPlayer.setOnReady(() -> {
                    mediaContainer.getChildren().add(view);
                    tileMediaPlayer.play();
                });
                
                tileMediaPlayer.setOnError(() -> logger.warning("Error in tile preview for " + filename));

            } catch (Exception e) {
                logger.log(Level.SEVERE, "Tile Preview Error", e);
            }
        }

        private void stopPreview() {
            if (tileMediaPlayer != null) {
                tileMediaPlayer.stop();
                tileMediaPlayer.dispose();
                tileMediaPlayer = null;
                
                // Restore placeholder
                mediaContainer.getChildren().clear();
                Label placeholder = new Label(filename + "\n(Hover for Preview)");
                placeholder.setStyle("-fx-text-fill: white; -fx-padding: 10;");
                mediaContainer.getChildren().add(placeholder);
            }
        }
    }

    // --- Server Configuration Panel (Utility) ---

    private VBox createConfigPanel() {
        cInput.setPrefWidth(50);
        qInput.setPrefWidth(50);
        
        HBox inputHBox = new HBox(10, 
            new Label("C (Threads):"), cInput, 
            new Label("Q (Queue Max):"), qInput,
            startButton
        );
        inputHBox.setAlignment(Pos.CENTER_LEFT);
        inputHBox.setPadding(new Insets(0, 0, 10, 0));
        
        VBox configVBox = new VBox(5, statusLabel, inputHBox);
        configVBox.setStyle("-fx-border-color: lightgray; -fx-padding: 10; -fx-border-radius: 5;");

        startButton.setOnAction(e -> startServer());
        return configVBox;
    }

    private void startServer() {
        try {
            int c = Integer.parseInt(cInput.getText());
            int q = Integer.parseInt(qInput.getText());
            
            if (serverThread != null && serverThread.isAlive()) {
                statusLabel.setText("Status: Server already running.");
                return;
            }

            serverManager = new Consumer();
            serverThread = new Thread(() -> {
                try {
                    serverManager.start(c, q, model); 
                    serverManager.blockUntilShutdown();
                } catch (IOException | InterruptedException e) {
                    Platform.runLater(() -> statusLabel.setText("Status: Server Error. See console."));
                    logger.log(Level.SEVERE, "gRPC Server failed to run.", e);
                }
            });
            serverThread.setDaemon(true); 
            serverThread.start();
            
            startButton.setDisable(true);
            statusLabel.setText("Status: RUNNING (C=" + c + ", Q=" + q + ")");
        } catch (NumberFormatException e) {
            statusLabel.setText("Status: Error - C and Q must be valid numbers.");
        }
    }
    
    private void shutdownServer() {
        if (serverManager != null) {
            try {
                serverManager.stop();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        stopAndDisposeCurrentMedia();
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}