package com.tattoosalon.client.ui;

import com.fasterxml.jackson.databind.JsonNode;
import com.tattoosalon.client.MainApp;
import com.tattoosalon.client.api.ApiClient;

import javafx.concurrent.Task;
import javafx.scene.control.Button;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

public class ScreenContext {
    public final MainApp app;
    public final ApiClient api;
    public final JsonNode user;

    public ScreenContext(MainApp app, ApiClient api, JsonNode user) {
        this.app = app;
        this.api = api;
        this.user = user;
    }

    public boolean admin() {
        return "ADMIN".equals(user.path("role").asText());
    }

    public boolean master() {
        return "MASTER".equals(user.path("role").asText());
    }

    public boolean client() {
        return "CLIENT".equals(user.path("role").asText());
    }

    public <T> void work(Callable<T> action, Consumer<T> success) {
        work(null, action, success);
    }

    public <T> void work(Button button, Callable<T> action, Consumer<T> success) {
        if (button != null) button.setDisable(true);
        app.busy(1);
        Task<T> task =
                new Task<>() {
                    @Override
                    protected T call() throws Exception {
                        return action.call();
                    }
                };
        task.setOnSucceeded(
                e -> {
                    app.busy(-1);
                    if (button != null) button.setDisable(false);
                    success.accept(task.getValue());
                });
        task.setOnFailed(
                e -> {
                    app.busy(-1);
                    if (button != null) button.setDisable(false);
                    app.message(task.getException().getMessage(), true);
                });
        app.executor().execute(task);
    }

    public void success(String text) {
        app.message(text, false);
    }
}
