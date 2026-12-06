package com.tattoosalon;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Partial recovery: original login layout and CSS; business operations are not connected. */
public class MainApp extends Application {
    @Override
    public void start(Stage primaryStage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/login.fxml"));
        primaryStage.setTitle("Тату-салон — восстановление исходного окна");
        primaryStage.setScene(new Scene(loader.load(), 460, 360));
        primaryStage.setMinWidth(460);
        primaryStage.setMinHeight(360);
        primaryStage.show();
    }
    public static void main(String[] args) {
        launch(args);
    }
}
