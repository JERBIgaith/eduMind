package org.example.edumind_ai;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.example.edumind_ai.data.DatabaseManager;

public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) throws Exception {
        // Initialize database tables on first launch
        DatabaseManager.initDatabase();

        // Show login screen first
        FXMLLoader loader = new FXMLLoader(
            getClass().getResource("/fxml/login.fxml")
        );
        Scene scene = new Scene(loader.load(), 900, 650);
        scene.getStylesheets().add(
            getClass().getResource("/styles/app.css").toExternalForm()
        );

        primaryStage.setTitle("EduMind AI — Connexion");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(700);
        primaryStage.setMinHeight(500);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
