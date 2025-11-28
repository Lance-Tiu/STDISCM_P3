package ps3.media;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.util.logging.Logger;
import java.util.logging.Level;

public class ConsumerGUI extends Application {

    private static final Logger logger = Logger.getLogger(ConsumerGUI.class.getName());
    private static final String VIDEO_DIR = "uploaded_videos" + File.separator;

    private Consumer serverManager;
    private Thread serverThread;
    private VideoUploadModel model;
    private Stage primaryStage;

    private BorderPane root;
    private StackPane mainContentArea;

    private TextField cInput = new TextField("2");
    private TextField qInput = new TextField("3");
    private Button startButton = new Button("Start gRPC Server");
    private Label statusLabel = new Label("Status: Not Running");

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

        // Attach same CSS as ProducerGUI
        var css = getClass().getResource("/style.css");
        if (css != null) {
            scene.getStylesheets().add(css.toExternalForm());
        }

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
     * Creates the main grid view for uploaded videos.
     */
    private ScrollPane createGridView() {
        TilePane tilePane = new TilePane();
        tilePane.setPadding(new Insets(10));
        tilePane.setHgap(15);
        tilePane.setVgap(15);
        tilePane.setPrefColumns(3);

        model.getUploadedVideos().addListener(
                (javafx.collections.ListChangeListener.Change<? extends String> c) -> {
                    while (c.next()) {
                        if (c.wasAdded()) {
                            c.getAddedSubList().forEach(filename -> {
                                Platform.runLater(() -> {
                                    // simple placeholder tile for now
                                    Label label = new Label(filename);
                                    VBox tile = new VBox(label);
                                    tile.setAlignment(Pos.CENTER);
                                    tile.setPadding(new Insets(10));
                                    tilePane.getChildren().add(tile);
                                });
                            });
                        }
                    }
                });

        model.getUploadedVideos().forEach(filename -> {
            Label label = new Label(filename);
            VBox tile = new VBox(label);
            tile.setAlignment(Pos.CENTER);
            tile.setPadding(new Insets(10));
            tilePane.getChildren().add(tile);
        });

        ScrollPane scrollPane = new ScrollPane(tilePane);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent;");
        // reuse same scroll-pane style
        scrollPane.getStyleClass().add("scroll-pane");
        return scrollPane;
    }

    // --- Server Configuration Panel (Utility) ---
    private VBox createConfigPanel() {
        cInput.setPrefWidth(50);
        qInput.setPrefWidth(50);

        // CSS id for the status label
        statusLabel.setId("status-label");

        HBox inputHBox = new HBox(
                10,
                new Label("C (Threads):"), cInput,
                new Label("Q (Queue Max):"), qInput,
                startButton
        );
        inputHBox.setAlignment(Pos.CENTER_LEFT);
        inputHBox.setPadding(new Insets(0, 0, 10, 0));

        VBox configVBox = new VBox(5, statusLabel, inputHBox);
        configVBox.setPadding(new Insets(10));
        configVBox.setStyle("-fx-border-color: lightgray; -fx-padding: 10; -fx-border-radius: 5;");
        // allow style.css to beautify this card
        configVBox.getStyleClass().add("config-panel");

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
    }

    public static void main(String[] args) {
        launch(args);
    }
}