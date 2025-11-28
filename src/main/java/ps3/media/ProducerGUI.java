package ps3.media;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ProducerGUI extends Application {
    private static final Logger logger = Logger.getLogger(ProducerGUI.class.getName());

    private TextField pInput = new TextField("5");
    private Button generateSelectorsButton = new Button("Set P and Generate Folder Selectors");
    private Button startUploadButton = new Button("Start Uploads");
    private Label statusLabel = new Label("Status: Ready. Set P and select directories.");
    private Label uploadSummaryLabel = new Label("Uploads: 0/0");
    private VBox folderSelectionContainer = new VBox(5);

    private Producer producer;
    private Thread producerThread;

    private List<Path> selectedFolderPaths = new ArrayList<>();

    private AtomicInteger totalVideosToUpload = new AtomicInteger(0);
    private AtomicInteger uploadedVideosCount = new AtomicInteger(0);

    // -----------------------------------------------------------

    private List<Path> collectVideosFromFolder(String folderPath) throws IOException {
        Path startPath = Paths.get(folderPath);

        if (!Files.exists(startPath) || !Files.isDirectory(startPath)) {
            throw new IOException("Folder not found or is not a directory: " + folderPath);
        }

        try (Stream<Path> stream = Files.walk(startPath, 1)) { // depth 1 = only direct children
            return stream
                    .filter(Files::isRegularFile)
                    .filter(p -> isVideoFile(p.getFileName().toString()))
                    .collect(Collectors.toList());
        }
    }

    private boolean isVideoFile(String filename) {
        String lowerCaseName = filename.toLowerCase();
        return lowerCaseName.endsWith(".mp4")
                || lowerCaseName.endsWith(".mov")
                || lowerCaseName.endsWith(".avi")
                || lowerCaseName.endsWith(".mkv");
    }

    // -----------------------------------------------------------

    @Override
    public void start(Stage primaryStage) {
        producer = new Producer();

        pInput.setPrefWidth(50);

        // CSS IDs for labels (style.css uses these)
        statusLabel.setId("status-label");
        uploadSummaryLabel.setId("upload-summary");

        HBox pBox = new HBox(10, new Label("P (Workers):"), pInput, generateSelectorsButton);
        pBox.setAlignment(Pos.CENTER_LEFT);

        VBox scrollContent = new VBox(10, folderSelectionContainer);
        scrollContent.setPadding(new Insets(5));

        ScrollPane scrollPane = new ScrollPane(scrollContent);
        scrollPane.setFitToWidth(true);
        scrollPane.setPrefHeight(150);
        // CSS class for scrollpane
        scrollPane.getStyleClass().add("scroll-pane");

        VBox configVBox = new VBox(10, pBox, scrollPane, startUploadButton, statusLabel, uploadSummaryLabel);
        configVBox.setPadding(new Insets(10));
        configVBox.setStyle("-fx-border-color: lightgray; -fx-padding: 10; -fx-border-radius: 5;");
        // CSS class for main panel
        configVBox.getStyleClass().add("config-panel");

        generateSelectorsButton.setOnAction(e -> generateFolderSelectors(primaryStage));
        startUploadButton.setOnAction(e -> startUploads());

        startUploadButton.setDisable(true);

        VBox root = new VBox(10, configVBox);
        root.setPadding(new Insets(10));

        Scene scene = new Scene(root, 500, 400);

        // Attach CSS from src/main/resources/style.css
        var css = getClass().getResource("/style.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }

        primaryStage.setTitle("Producer (Media Upload Client)");
        primaryStage.setScene(scene);
        primaryStage.show();

        primaryStage.setOnCloseRequest(e -> shutdownProducer());
    }

    /**
     * Dynamically generates the folder selection UI based on the P input value.
     */
    private void generateFolderSelectors(Stage stage) {
        int numProducers;
        try {
            numProducers = Integer.parseInt(pInput.getText());
            if (numProducers <= 0) {
                statusLabel.setText("Status: Error - P must be a positive integer.");
                return;
            }
        } catch (NumberFormatException e) {
            statusLabel.setText("Status: Error - P must be a valid number.");
            return;
        }

        folderSelectionContainer.getChildren().clear();
        selectedFolderPaths.clear();

        for (int i = 0; i < numProducers; i++) {
            // Placeholder path
            selectedFolderPaths.add(null);

            final int workerIndex = i;
            Label workerLabel = new Label("Worker " + (i + 1) + " Folder:");
            TextField pathDisplay = new TextField("No folder selected");
            pathDisplay.setEditable(false);

            Button selectButton = new Button("Select");

            selectButton.setOnAction(e -> {
                DirectoryChooser dirChooser = new DirectoryChooser();
                dirChooser.setTitle("Select folder for Worker " + (workerIndex + 1));
                File selected = dirChooser.showDialog(stage);

                if (selected != null) {
                    Path selectedPath = selected.toPath();
                    pathDisplay.setText(selectedPath.toString());
                    selectedFolderPaths.set(workerIndex, selectedPath);
                    validateInputs();
                }
            });

            // One selector row
            HBox selectorRow = new HBox(10, workerLabel, pathDisplay, selectButton);
            HBox.setHgrow(pathDisplay, Priority.ALWAYS);
            selectorRow.setAlignment(Pos.CENTER_LEFT);

            // CSS classes for folder row + path field + select button
            selectorRow.getStyleClass().add("folder-row");
            pathDisplay.getStyleClass().add("path-display");
            selectButton.getStyleClass().add("secondary-button");

            folderSelectionContainer.getChildren().add(selectorRow);
        }

        statusLabel.setText("Status: Generated " + numProducers + " folder selectors.");
        validateInputs();
    }

    /**
     * Checks if P is set and all folders have been selected.
     */
    private void validateInputs() {
        startUploadButton.setDisable(true);
        if (selectedFolderPaths.isEmpty()) {
            return;
        }

        boolean allSelected = selectedFolderPaths.stream().allMatch(p -> p != null);
        if (allSelected) {
            startUploadButton.setDisable(false);
            statusLabel.setText("Status: All folders selected. Ready to start.");
        } else {
            statusLabel.setText("Status: Please select a folder for every worker.");
        }
    }

    private void startUploads() {
        if (startUploadButton.isDisabled()) return;

        try {
            int numProducers = Integer.parseInt(pInput.getText());

            // 1. Validate all paths and calculate total videos
            List<Path> allVideoFiles = new ArrayList<>();
            List<Path> validProducerFolderPaths = new ArrayList<>();

            for (Path folderPath : selectedFolderPaths) {
                List<Path> filesInFolder = collectVideosFromFolder(folderPath.toString());

                if (!filesInFolder.isEmpty()) {
                    validProducerFolderPaths.add(folderPath);
                    allVideoFiles.addAll(filesInFolder);
                } else {
                    logger.warning("Folder " + folderPath.getFileName() + " contains no video files and will be skipped.");
                }
            }

            if (validProducerFolderPaths.isEmpty() || allVideoFiles.isEmpty()) {
                statusLabel.setText("Status: Error - No video files found in any selected folder. Exiting.");
                return;
            }

            // 2. Setup progress tracking based on total files found
            totalVideosToUpload.set(allVideoFiles.size());
            uploadedVideosCount.set(0);
            updateSummaryLabel();

            statusLabel.setText("Status: Starting " + validProducerFolderPaths.size()
                    + " workers to process " + totalVideosToUpload.get() + " files...");
            disableControls(true);

            // 3. Launch the producer thread, passing the actual list of folders with files
            producerThread = new Thread(() -> {
                producer.start(numProducers, validProducerFolderPaths, this::updateProgress);

                Platform.runLater(() -> {
                    String finalMessage =
                            (uploadedVideosCount.get() == totalVideosToUpload.get())
                                    ? "All " + totalVideosToUpload.get() + " videos uploaded successfully!"
                                    : "Uploads finished. " + uploadedVideosCount.get() + " of "
                                      + totalVideosToUpload.get() + " videos completed.";
                    statusLabel.setText("Status: " + finalMessage);
                    disableControls(false);
                });
            });
            producerThread.setDaemon(true);
            producerThread.start();

        } catch (NumberFormatException e) {
            statusLabel.setText("Status: Error - P must be a valid number.");
        } catch (IOException e) {
            statusLabel.setText("Status: Error reading directories. Ensure all paths are valid directories.");
            logger.log(Level.SEVERE, "Error during directory validation", e);
            disableControls(false);
        }
    }

    /**
     * Callback method for ProducerWorker to update the GUI progress.
     */
    public void updateProgress(String filename) {
        Platform.runLater(() -> {
            uploadedVideosCount.incrementAndGet();
            updateSummaryLabel();
        });
    }

    private void updateSummaryLabel() {
        uploadSummaryLabel.setText(String.format("Uploads: %d/%d (%.0f%%)",
                uploadedVideosCount.get(),
                totalVideosToUpload.get(),
                (totalVideosToUpload.get() > 0
                        ? (uploadedVideosCount.get() * 100.0 / totalVideosToUpload.get())
                        : 0.0)
        ));
    }

    private void shutdownProducer() {
        if (producer != null) {
            producer.shutdown();
        }
    }

    private void disableControls(boolean disable) {
        pInput.setDisable(disable);
        generateSelectorsButton.setDisable(disable);
        startUploadButton.setDisable(disable || !selectedFolderPaths.stream().allMatch(p -> p != null));

        folderSelectionContainer.getChildren().forEach(node -> node.setDisable(disable));
    }

    public static void main(String[] args) {
        launch(args);
    }
}