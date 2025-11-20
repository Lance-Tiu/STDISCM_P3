package ps3.media;
// Note that this code is currently just a placeholder, wanted to see if it works
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

public class ConsumerGUI extends Application {

    private ListView<String> videoList;

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Media Upload Consumer");

        videoList = new ListView<>();
        videoList.getItems().addAll("example_video.mp4"); 

        BorderPane root = new BorderPane();
        root.setCenter(videoList);

        Scene scene = new Scene(root, 600, 400);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
