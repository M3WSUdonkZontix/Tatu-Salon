package com.tattoosalon.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.tattoosalon.client.api.ApiClient;

import javafx.application.Application;
import javafx.stage.Stage;

import java.nio.file.Path;

/** Local UI verification harness. It uses real tokens issued by the server, not an auth bypass. */
public class QaLauncher {
    public static void main(String[] args) {
        Application.launch(QaApplication.class, args);
    }

    public static class QaApplication extends Application {
        private MainApp app;

        @Override
        public void start(Stage stage) throws Exception {
            JsonNode state =
                    ApiClient.JSON.readTree(Path.of(System.getenv("SALON_QA_AUTH_FILE")).toFile());
            String role = getParameters().getRaw().getFirst();
            JsonNode auth =
                    role.equals("admin")
                            ? state.path("admin")
                            : state.path("accounts").path(role).path("auth");
            if (auth.path("token").asText().isBlank())
                throw new IllegalArgumentException("No real session for test role");
            app = new MainApp();
            app.start(stage);
            app.authenticated(auth);
            stage.setTitle("Тату-салон — проверка: " + role);
        }

        @Override
        public void stop() {
            if (app != null) app.stop();
        }
    }
}
