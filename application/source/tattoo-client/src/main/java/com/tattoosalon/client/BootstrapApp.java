package com.tattoosalon.client;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** Technical bootstrap only. This is not the final redesigned salon interface. */
public class BootstrapApp extends Application {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    @Override
    public void start(Stage stage) {
        Label title = new Label("Тату-салон • техническая основа");
        title.setStyle("-fx-font-size: 19px; -fx-font-weight: bold;");
        Label details = new Label("JavaFX → REST API Spring Boot.\nБизнес-функции и PostgreSQL ещё не подключены.\nОкончательный дизайн ожидает согласования.");
        details.setWrapText(true);
        Label result = new Label("Соединение с сервером ещё не проверялось.");
        result.setWrapText(true);
        Button check = new Button("Проверить сервер");
        check.setOnAction(event -> {
            check.setDisable(true);
            result.setText("Проверка соединения…");
            try {
                String base = System.getProperty("salon.api.url", "http://127.0.0.1:18083");
                HttpRequest request = HttpRequest.newBuilder(URI.create(base + "/api/health"))
                        .timeout(Duration.ofSeconds(5)).GET().build();
                http.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                        .whenComplete((response, failure) -> Platform.runLater(() -> {
                            check.setDisable(false);
                            result.setText(failure == null ? "HTTP " + response.statusCode() + "\n" + response.body()
                                    : "Сервер недоступен. Проверьте адрес и запуск сервера.");
                        }));
            } catch (IllegalArgumentException ex) {
                check.setDisable(false);
                result.setText("Некорректный адрес сервера в salon.api.url.");
            }
        });
        VBox root = new VBox(18, title, details, check, result);
        root.setPadding(new Insets(28));
        stage.setTitle("Тату-салон — JavaFX / REST, этап 1");
        stage.setScene(new Scene(root, 620, 340));
        stage.setMinWidth(500);
        stage.setMinHeight(340);
        stage.show();
    }
    public static void main(String[] args) { launch(args); }
}
