package com.tattoosalon.client.ui;

import com.fasterxml.jackson.databind.JsonNode;
import com.tattoosalon.client.api.ApiClient;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;

public class BookingView {
    private final ScreenContext c;

    public BookingView(ScreenContext c) {
        this.c = c;
    }

    public Node view(Long seedMaster, LocalDate seedDate, String seedTime) {
        ComboBox<Ui.Choice> masters = new ComboBox<>(), services = new ComboBox<>();
        masters.setMaxWidth(Double.MAX_VALUE);
        services.setMaxWidth(Double.MAX_VALUE);
        DatePicker date = new DatePicker(seedDate == null ? LocalDate.now().plusDays(1) : seedDate);
        date.setEditable(false);
        date.setDayCellFactory(
                p ->
                        new DateCell() {
                            @Override
                            public void updateItem(LocalDate day, boolean empty) {
                                super.updateItem(day, empty);
                                setDisable(empty || !day.isAfter(LocalDate.now()));
                            }
                        });
        ComboBox<String> time = new ComboBox<>();
        time.setPromptText("Выберите свободное время");
        time.setMaxWidth(Double.MAX_VALUE);
        Label details = Ui.label("Загружаем мастеров и услуги…", "muted");
        Label note =
                Ui.label(
                        "Рабочие часы: 10:00–20:00. Время обоих филиалов — саратовское (UTC+4)."
                                + " Стоимость фиксируется при записи.",
                        "muted");
        Button book = new Button("Подтвердить запись");
        book.getStyleClass().add("primary");
        book.setDisable(true);
        Runnable slots =
                () -> {
                    if (masters.getValue() == null
                            || services.getValue() == null
                            || date.getValue() == null) return;
                    Ui.Choice master = masters.getValue(), service = services.getValue();
                    LocalDate day = date.getValue();
                    int duration = service.data().path("durationMinutes").asInt();
                    details.setText(
                            "Стоимость: "
                                    + Ui.text(service.data(), "basePrice")
                                    + " ₽   ·   "
                                    + duration
                                    + " мин.");
                    book.setDisable(true);
                    time.getItems().clear();
                    c.work(
                            () ->
                                    c.api.get(
                                            "/api/masters/"
                                                    + master.id()
                                                    + "/calendar?date="
                                                    + day),
                            busy -> {
                                if (masters.getValue() != master
                                        || services.getValue() != service
                                        || !day.equals(date.getValue())) return;
                                for (LocalTime t = LocalTime.of(10, 0);
                                        !t.isAfter(LocalTime.of(19, 30));
                                        t = t.plusMinutes(30)) {
                                    LocalDateTime start = day.atTime(t),
                                            end = start.plusMinutes(duration);
                                    boolean available =
                                            end.toLocalDate().equals(day)
                                                    && !end.toLocalTime()
                                                            .isAfter(LocalTime.of(20, 0));
                                    for (JsonNode row : busy) {
                                        LocalDateTime
                                                otherStart =
                                                        LocalDateTime.parse(
                                                                Ui.text(row, "appointmentTime")),
                                                otherEnd =
                                                        LocalDateTime.parse(
                                                                Ui.text(row, "endTime"));
                                        if (start.isBefore(otherEnd) && end.isAfter(otherStart))
                                            available = false;
                                    }
                                    if (available) time.getItems().add(t.toString());
                                }
                                if (seedTime != null && time.getItems().contains(seedTime))
                                    time.setValue(seedTime);
                                else if (!time.getItems().isEmpty())
                                    time.getSelectionModel().selectFirst();
                                book.setDisable(time.getItems().isEmpty());
                                if (time.getItems().isEmpty())
                                    details.setText(
                                            "На эту дату нет подходящих интервалов. Можно оставить"
                                                    + " заявку в листе ожидания.");
                            });
                };
        masters.setOnAction(e -> slots.run());
        services.setOnAction(e -> slots.run());
        date.setOnAction(e -> slots.run());
        c.work(
                () -> {
                    var r = ApiClient.JSON.createObjectNode();
                    r.set("masters", c.api.get("/api/masters"));
                    r.set("services", c.api.get("/api/services"));
                    return r;
                },
                data -> {
                    Ui.choices(
                            masters,
                            data.path("masters"),
                            r -> Ui.text(r, "fullName") + " · " + Ui.text(r, "city"),
                            false);
                    if (seedMaster != null) Ui.choose(masters, seedMaster);
                    Ui.choices(services, data.path("services"), r -> Ui.text(r, "name"), false);
                    if (masters.getItems().isEmpty())
                        details.setText("Администратор ещё не добавил мастеров");
                    slots.run();
                });
        book.setOnAction(
                e -> {
                    if (time.getValue() == null) return;
                    c.work(
                            book,
                            () ->
                                    c.api.post(
                                            "/api/appointments",
                                            Map.of(
                                                    "masterId",
                                                    masters.getValue().id(),
                                                    "serviceId",
                                                    services.getValue().id(),
                                                    "appointmentTime",
                                                    date.getValue()
                                                            + "T"
                                                            + time.getValue()
                                                            + ":00")),
                            r -> {
                                c.app.show("Записи");
                                c.success("Запись №" + r.path("id").asText() + " сохранена");
                            });
                });
        Button wait =
                Ui.button(
                        "Добавить в лист ожидания",
                        () -> {
                            if (masters.getValue() == null || services.getValue() == null) {
                                Ui.info("Выберите мастера и услугу");
                                return;
                            }
                            c.work(
                                    () ->
                                            c.api.post(
                                                    "/api/waitlist",
                                                    Map.of(
                                                            "masterId",
                                                            masters.getValue().id(),
                                                            "serviceId",
                                                            services.getValue().id(),
                                                            "preferredDate",
                                                            date.getValue().toString())),
                                    r -> {
                                        c.app.show("Лист ожидания");
                                        c.success("Заявка на выбранную дату сохранена");
                                    });
                        });
        GridPane form = new GridPane();
        form.setVgap(14);
        form.setHgap(24);
        form.setPadding(new Insets(24));
        form.getStyleClass().add("card");
        form.addRow(0, new Label("Мастер / филиал"), masters);
        form.addRow(1, new Label("Услуга"), services);
        form.addRow(2, new Label("Дата"), date);
        form.addRow(3, new Label("Свободное время"), time);
        VBox body = new VBox(22, form, details, note, new HBox(12, book, wait));
        body.setMaxWidth(800);
        return Ui.page(
                "Новая запись", "Выберите мастера, услугу и подходящий свободный интервал", body);
    }
}
