package com.tattoosalon.client.ui;

import com.fasterxml.jackson.databind.JsonNode;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public final class Ui {
    private Ui() {}

    public record Choice(long id, String label, JsonNode data) {
        @Override
        public String toString() {
            return label;
        }
    }

    public static String text(JsonNode r, String key) {
        JsonNode v = r.path(key);
        return v.isNull() ? "" : v.asText("");
    }

    public static String date(String value) {
        if (value == null || value.isBlank()) return "—";
        try {
            return LocalDateTime.parse(value.substring(0, Math.min(value.length(), 19)))
                    .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"));
        } catch (Exception ex) {
            return value;
        }
    }

    public static String status(String value) {
        return switch (value) {
            case "CONFIRMED" -> "Подтверждена";
            case "COMPLETED" -> "Завершена";
            case "CANCELED" -> "Отменена";
            case "WAITING" -> "Ожидание";
            case "OFFERED" -> "Предложено время";
            case "BOOKED" -> "Запись создана";
            default -> value;
        };
    }

    public static Button button(String text, Runnable action) {
        Button b = new Button(text);
        b.setOnAction(e -> action.run());
        return b;
    }

    public static Label label(String text, String style) {
        Label l = new Label(text);
        l.getStyleClass().add(style);
        l.setWrapText(true);
        return l;
    }

    public static VBox page(String title, String subtitle, Node... nodes) {
        VBox b = new VBox(18);
        b.setPadding(new Insets(28));
        b.getChildren().addAll(label(title, "page-title"), label(subtitle, "muted"));
        b.getChildren().addAll(nodes);
        return b;
    }

    public static TextField field(String prompt) {
        TextField f = new TextField();
        f.setPromptText(prompt);
        return f;
    }

    public static TableView<JsonNode> table() {
        TableView<JsonNode> t = new TableView<>();
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        t.setPlaceholder(new Label("Пока нет записей"));
        VBox.setVgrow(t, Priority.ALWAYS);
        return t;
    }

    public static void column(TableView<JsonNode> t, String title, String key, double width) {
        column(t, title, r -> text(r, key), width);
    }

    public static void column(
            TableView<JsonNode> t, String title, Function<JsonNode, String> value, double width) {
        TableColumn<JsonNode, String> c = new TableColumn<>(title);
        c.setPrefWidth(width);
        c.setCellValueFactory(d -> new ReadOnlyStringWrapper(value.apply(d.getValue())));
        t.getColumns().add(c);
    }

    public static void rows(TableView<JsonNode> table, JsonNode array) {
        List<JsonNode> list = new ArrayList<>();
        array.forEach(list::add);
        table.setItems(FXCollections.observableArrayList(list));
    }

    public static void choices(
            ComboBox<Choice> box, JsonNode data, Function<JsonNode, String> label, boolean all) {
        List<Choice> list = new ArrayList<>();
        if (all) list.add(new Choice(0, "Все", null));
        for (JsonNode r : data) list.add(new Choice(r.path("id").asLong(), label.apply(r), r));
        box.setItems(FXCollections.observableArrayList(list));
        if (!list.isEmpty()) box.getSelectionModel().selectFirst();
    }

    public static JsonNode selected(TableView<JsonNode> table) {
        JsonNode r = table.getSelectionModel().getSelectedItem();
        if (r == null) info("Сначала выберите строку");
        return r;
    }

    public static void info(String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        a.setHeaderText(null);
        a.setTitle("Тату-салон");
        a.showAndWait();
    }

    public static boolean confirm(String message) {
        Alert a =
                new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        a.setHeaderText("Подтверждение действия");
        return a.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    public static Dialog<ButtonType> form(String title, Object... pairs) {
        Dialog<ButtonType> d = new Dialog<>();
        d.setTitle(title);
        d.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        GridPane grid = new GridPane();
        grid.setVgap(13);
        grid.setHgap(20);
        grid.setPadding(new Insets(20));
        for (int i = 0; i < pairs.length; i += 2) {
            grid.add(new Label((String) pairs[i]), 0, i / 2);
            Node node = (Node) pairs[i + 1];
            grid.add(node, 1, i / 2);
        }
        d.getDialogPane().setContent(grid);
        d.getDialogPane()
                .getStylesheets()
                .add(Ui.class.getResource("/css/salon.css").toExternalForm());
        d.getDialogPane().setPrefWidth(560);
        return d;
    }

    public static void choose(ComboBox<Choice> box, long id) {
        for (Choice c : box.getItems())
            if (c.id() == id) {
                box.setValue(c);
                return;
            }
    }

    public static int integer(TextField f, String label) {
        try {
            return Integer.parseInt(f.getText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + ": требуется целое число");
        }
    }
}
