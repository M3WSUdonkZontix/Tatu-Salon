package com.tattoosalon.client.ui;

import com.fasterxml.jackson.databind.JsonNode;

import javafx.concurrent.Worker;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebView;

import java.math.BigDecimal;
import java.util.Map;

public class MapView {
    private final ScreenContext c;

    public MapView(ScreenContext c) {
        this.c = c;
    }

    public Node view() {
        WebView web = new WebView();
        web.setContextMenuEnabled(false);
        web.getEngine().setUserAgent("TattooSalonPractice/1.0 JavaFX");
        Label state = Ui.label("Загрузка карты…", "muted");
        Button
                all =
                        Ui.button(
                                "Оба филиала",
                                () -> web.getEngine().executeScript("window.showBranches()")),
                world =
                        Ui.button(
                                "Карта мира",
                                () -> web.getEngine().executeScript("window.zoomWorld()")),
                engels =
                        Ui.button(
                                "Энгельс",
                                () -> web.getEngine().executeScript("window.focusCity('Энгельс')")),
                saratov =
                        Ui.button(
                                "Саратов",
                                () -> web.getEngine().executeScript("window.focusCity('Саратов')"));
        Button[] controls = {all, world, engels, saratov};
        for (Button b : controls) b.setDisable(true);
        web.getEngine()
                .getLoadWorker()
                .stateProperty()
                .addListener(
                        (o, old, value) -> {
                            if (value == Worker.State.SUCCEEDED) {
                                for (Button b : controls) b.setDisable(false);
                                state.setText(
                                        "Карта требует интернет; точки филиалов —"
                                                + " демонстрационные");
                            } else if (value == Worker.State.FAILED)
                                state.setText(
                                        "Карта недоступна. Проверьте сервер и интернет. Список"
                                                + " филиалов остаётся справа");
                        });
        web.getEngine().load(c.api.base() + "/map/index.html");
        VBox branches = new VBox(15);
        branches.setPrefWidth(275);
        branches.setStyle("-fx-padding:0 0 0 20;");
        c.work(
                () -> c.api.get("/api/salons"),
                rows -> {
                    for (JsonNode r : rows) {
                        VBox card =
                                new VBox(
                                        10,
                                        Ui.label(Ui.text(r, "city"), "section-title"),
                                        Ui.label(Ui.text(r, "name"), "muted"),
                                        Ui.label(Ui.text(r, "address"), "muted"),
                                        Ui.label(
                                                r.path("demo").asBoolean()
                                                        ? "ДЕМОНСТРАЦИОННАЯ ТОЧКА"
                                                        : "АДРЕС ФИЛИАЛА",
                                                "eyebrow"));
                        card.getStyleClass().add("card");
                        if (c.admin())
                            card.getChildren().add(Ui.button("Изменить данные", () -> edit(r)));
                        branches.getChildren().add(card);
                    }
                });
        BorderPane area = new BorderPane(web);
        area.setRight(branches);
        VBox.setVgrow(area, javafx.scene.layout.Priority.ALWAYS);
        return Ui.page(
                "Студия на карте",
                "Энгельс и Саратов, Россия. Координаты относятся к учебным филиалам",
                new HBox(12, all, world, engels, saratov),
                area,
                state);
    }

    private void edit(JsonNode row) {
        TextField name = new TextField(Ui.text(row, "name")),
                city = new TextField(Ui.text(row, "city")),
                address = new TextField(Ui.text(row, "address")),
                lat = new TextField(Ui.text(row, "latitude")),
                lon = new TextField(Ui.text(row, "longitude"));
        CheckBox demo = new CheckBox("Учебная демонстрационная точка");
        demo.setSelected(row.path("demo").asBoolean());
        Dialog<ButtonType> d =
                Ui.form(
                        "Данные филиала",
                        "Название",
                        name,
                        "Город",
                        city,
                        "Адрес",
                        address,
                        "Широта",
                        lat,
                        "Долгота",
                        lon,
                        "Тип точки",
                        demo);
        Button save = (Button) d.getDialogPane().lookupButton(ButtonType.OK);
        save.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                e -> {
                    e.consume();
                    try {
                        Map<String, Object> body =
                                Map.of(
                                        "name",
                                        name.getText(),
                                        "city",
                                        city.getText(),
                                        "address",
                                        address.getText(),
                                        "latitude",
                                        new BigDecimal(lat.getText()),
                                        "longitude",
                                        new BigDecimal(lon.getText()),
                                        "demo",
                                        demo.isSelected());
                        c.work(
                                save,
                                () ->
                                        c.api.put(
                                                "/api/admin/salons/" + row.path("id").asLong(),
                                                body),
                                r -> {
                                    d.close();
                                    c.app.show("Карта салонов");
                                });
                    } catch (NumberFormatException ex) {
                        Ui.info("Координаты вводятся числами с точкой");
                    }
                });
        d.showAndWait();
    }
}
