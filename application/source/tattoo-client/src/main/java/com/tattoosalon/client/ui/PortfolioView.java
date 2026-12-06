package com.tattoosalon.client.ui;

import com.fasterxml.jackson.databind.JsonNode;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.Map;

/** Portfolio display and review forms. The server independently checks every permission. */
public class PortfolioView {
    private final ScreenContext context;

    public PortfolioView(ScreenContext context) {
        this.context = context;
    }

    public Node view() {
        ComboBox<Ui.Choice> master = new ComboBox<>();
        FlowPane gallery = new FlowPane(18, 18);
        ScrollPane scroll = new ScrollPane(gallery);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        Runnable reload = () -> loadGallery(master, gallery);
        context.work(
                () -> context.api.get("/api/masters"),
                rows -> {
                    Ui.choices(master, rows, r -> Ui.text(r, "fullName"), true);
                    reload.run();
                });
        master.setOnAction(e -> reload.run());
        HBox actions = new HBox(12, master, Ui.button("Обновить", reload));
        if (context.master())
            actions.getChildren().add(Ui.button("Добавить эскиз", () -> upload(reload)));
        return Ui.page(
                "Портфолио",
                "Работы мастеров студии. Нажмите на изображение, чтобы рассмотреть его",
                actions,
                scroll);
    }

    private void loadGallery(ComboBox<Ui.Choice> master, FlowPane gallery) {
        String query =
                master.getValue() == null || master.getValue().id() == 0
                        ? ""
                        : "?masterId=" + master.getValue().id();
        context.work(
                () -> context.api.get("/api/sketches" + query),
                rows -> {
                    gallery.getChildren().clear();
                    if (rows.isEmpty())
                        gallery.getChildren()
                                .add(
                                        Ui.label(
                                                "Работы появятся после загрузки эскизов мастером",
                                                "muted"));
                    for (JsonNode row : rows) gallery.getChildren().add(sketchCard(row));
                });
    }

    private VBox sketchCard(JsonNode sketch) {
        ImageView image = new ImageView();
        image.setFitWidth(240);
        image.setFitHeight(200);
        image.setPreserveRatio(true);
        VBox card =
                new VBox(
                        12,
                        image,
                        Ui.label(Ui.text(sketch, "title"), "section-title"),
                        Ui.label(Ui.text(sketch, "masterName"), "muted"));
        card.setPrefWidth(270);
        card.getStyleClass().add("card");
        context.work(
                () -> context.api.image(sketch.path("id").asLong()),
                bytes -> {
                    image.setImage(new Image(new ByteArrayInputStream(bytes)));
                    image.setOnMouseClicked(
                            e -> enlarge(image.getImage(), Ui.text(sketch, "title")));
                });
        boolean own =
                context.master()
                        && context.user.path("masterId").asLong()
                                == sketch.path("masterId").asLong();
        if (context.admin() || own)
            card.getChildren().add(Ui.button("Удалить эскиз", () -> deleteSketch(sketch)));
        return card;
    }

    private void deleteSketch(JsonNode sketch) {
        if (!Ui.confirm("Удалить этот эскиз из портфолио?")) return;
        context.work(
                () -> context.api.delete("/api/sketches/" + sketch.path("id").asLong()),
                r -> context.app.show("Портфолио"));
    }

    private void enlarge(Image image, String title) {
        ImageView large = new ImageView(image);
        large.setFitWidth(860);
        large.setFitHeight(650);
        large.setPreserveRatio(true);
        Stage window = new Stage();
        window.setTitle(title);
        window.setScene(new Scene(new StackPane(large), 900, 700));
        window.show();
    }

    private void upload(Runnable reload) {
        FileChooser choose = new FileChooser();
        choose.setTitle("Изображение эскиза");
        choose.getExtensionFilters()
                .add(new FileChooser.ExtensionFilter("PNG и JPEG", "*.png", "*.jpg", "*.jpeg"));
        File file = choose.showOpenDialog(null);
        if (file == null) return;
        TextField title = Ui.field("Название эскиза");
        title.setText(file.getName());
        Dialog<ButtonType> dialog = Ui.form("Добавить эскиз", "Название", title);
        Button save = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        save.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                e -> {
                    e.consume();
                    context.work(
                            save,
                            () -> context.api.upload(file.toPath(), title.getText()),
                            r -> {
                                dialog.close();
                                reload.run();
                            });
                });
        dialog.showAndWait();
    }

    public Node reviews() {
        ComboBox<Ui.Choice> master = new ComboBox<>();
        TableView<JsonNode> table = Ui.table();
        Ui.column(table, "Клиент", "clientName", 160);
        Ui.column(table, "Мастер", "masterName", 180);
        Ui.column(table, "Оценка", "rating", 70);
        Ui.column(table, "Отзыв", "comment", 430);
        Runnable reload = () -> loadReviews(master, table);
        context.work(
                () -> context.api.get("/api/masters"),
                rows -> {
                    Ui.choices(master, rows, r -> Ui.text(r, "fullName"), true);
                    reload.run();
                });
        master.setOnAction(e -> reload.run());
        HBox actions = new HBox(12, master, Ui.button("Обновить", reload));
        if (context.client())
            actions.getChildren().add(Ui.button("Оставить отзыв", () -> reviewForm(reload)));
        return Ui.page(
                "Отзывы",
                "Отзыв доступен клиенту после завершённого сеанса у выбранного мастера",
                actions,
                table);
    }

    private void loadReviews(ComboBox<Ui.Choice> master, TableView<JsonNode> table) {
        String query =
                master.getValue() == null || master.getValue().id() == 0
                        ? ""
                        : "?masterId=" + master.getValue().id();
        context.work(() -> context.api.get("/api/reviews" + query), rows -> Ui.rows(table, rows));
    }

    private void reviewForm(Runnable reload) {
        context.work(() -> context.api.get("/api/masters"), rows -> reviewDialog(rows, reload));
    }

    private void reviewDialog(JsonNode masters, Runnable reload) {
        ComboBox<Ui.Choice> master = new ComboBox<>();
        Ui.choices(master, masters, r -> Ui.text(r, "fullName"), false);
        ComboBox<Integer> rating = new ComboBox<>();
        rating.getItems().addAll(5, 4, 3, 2, 1);
        rating.setValue(5);
        TextArea text = new TextArea();
        text.setWrapText(true);
        text.setPrefRowCount(4);
        Dialog<ButtonType> dialog =
                Ui.form(
                        "Отзыв о посещении",
                        "Мастер",
                        master,
                        "Оценка",
                        rating,
                        "Комментарий",
                        text);
        Button save = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        save.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                e -> {
                    e.consume();
                    if (master.getValue() == null) {
                        Ui.info("Выберите мастера");
                        return;
                    }
                    Map<String, Object> body =
                            Map.of(
                                    "masterId",
                                    master.getValue().id(),
                                    "rating",
                                    rating.getValue(),
                                    "comment",
                                    text.getText());
                    context.work(
                            save,
                            () -> context.api.post("/api/reviews", body),
                            r -> {
                                dialog.close();
                                reload.run();
                            });
                });
        dialog.showAndWait();
    }
}
