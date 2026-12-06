package com.tattoosalon.client.ui;

import com.fasterxml.jackson.databind.JsonNode;

import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;

import java.time.LocalDate;
import java.util.Map;

public class AppointmentsView {
    private final ScreenContext c;

    public AppointmentsView(ScreenContext c) {
        this.c = c;
    }

    public Node view() {
        DatePicker from = new DatePicker(LocalDate.now().minusDays(7)),
                to = new DatePicker(LocalDate.now().plusMonths(2));
        ComboBox<String> status = new ComboBox<>();
        status.getItems().addAll("Все статусы", "Подтверждена", "Завершена", "Отменена");
        status.getSelectionModel().selectFirst();
        TableView<JsonNode> table = Ui.table();
        Ui.column(table, "Сеанс", r -> Ui.date(Ui.text(r, "appointmentTime")), 165);
        Ui.column(table, "Мастер", "masterName", 170);
        if (!c.client()) Ui.column(table, "Клиент", "clientName", 165);
        Ui.column(table, "Услуга", "serviceName", 190);
        Ui.column(table, "Город", "city", 100);
        Ui.column(table, "Статус", r -> Ui.status(Ui.text(r, "status")), 140);
        Ui.column(table, "Стоимость", r -> Ui.text(r, "finalPrice") + " ₽", 100);
        Runnable load =
                () -> {
                    if (from.getValue() == null || to.getValue() == null) return;
                    String s =
                            switch (status.getSelectionModel().getSelectedIndex()) {
                                case 1 -> "CONFIRMED";
                                case 2 -> "COMPLETED";
                                case 3 -> "CANCELED";
                                default -> "";
                            };
                    c.work(
                            () ->
                                    c.api.get(
                                            "/api/appointments?from="
                                                    + from.getValue()
                                                    + "&to="
                                                    + to.getValue()
                                                    + "&status="
                                                    + s),
                            r -> Ui.rows(table, r));
                };
        HBox actions = new HBox(12);
        actions.getChildren()
                .add(
                        Ui.button(
                                "Отменить запись",
                                () -> {
                                    JsonNode r = Ui.selected(table);
                                    if (r != null && Ui.confirm("Отменить выбранную запись?"))
                                        c.work(
                                                () ->
                                                        c.api.put(
                                                                "/api/appointments/"
                                                                        + r.path("id").asLong()
                                                                        + "/status",
                                                                Map.of("status", "CANCELED")),
                                                x -> {
                                                    load.run();
                                                    c.success("Запись отменена");
                                                });
                                }));
        if (!c.client()) {
            actions.getChildren()
                    .add(
                            Ui.button(
                                    "Завершить сеанс",
                                    () -> {
                                        JsonNode r = Ui.selected(table);
                                        if (r != null)
                                            c.work(
                                                    () ->
                                                            c.api.put(
                                                                    "/api/appointments/"
                                                                            + r.path("id").asLong()
                                                                            + "/status",
                                                                    Map.of("status", "COMPLETED")),
                                                    x -> {
                                                        load.run();
                                                        c.success("Сеанс завершён");
                                                    });
                                    }));
            actions.getChildren()
                    .add(
                            Ui.button(
                                    "В архив",
                                    () -> {
                                        JsonNode r = Ui.selected(table);
                                        if (r != null
                                                && Ui.confirm(
                                                        "Убрать завершённую или отменённую запись в"
                                                                + " архив? История сохранится."))
                                            c.work(
                                                    () ->
                                                            c.api.delete(
                                                                    "/api/appointments/"
                                                                            + r.path("id")
                                                                                    .asLong()),
                                                    x -> load.run());
                                    }));
        }
        actions.getChildren()
                .add(
                        Ui.button(
                                "История статусов",
                                () -> {
                                    JsonNode r = Ui.selected(table);
                                    if (r != null)
                                        c.app.content("История", history(r.path("id").asLong()));
                                }));
        load.run();
        return Ui.page(
                c.client() ? "Мои записи" : "Записи студии",
                "Фильтруйте по датам и статусу. Изменения сохраняются в общей базе",
                new HBox(12, from, to, status, Ui.button("Применить фильтры", load)),
                table,
                actions);
    }

    public Node history(Long id) {
        TableView<JsonNode> table = Ui.table();
        Ui.column(table, "Запись №", "appointmentId", 80);
        Ui.column(table, "Когда", r -> Ui.date(Ui.text(r, "changedAt")), 170);
        Ui.column(table, "Клиент", "clientName", 160);
        Ui.column(table, "Мастер", "masterName", 160);
        Ui.column(table, "Было", r -> Ui.status(Ui.text(r, "oldStatus")), 120);
        Ui.column(table, "Стало", r -> Ui.status(Ui.text(r, "newStatus")), 140);
        Ui.column(table, "Кем изменено", "actorName", 140);
        c.work(
                () -> c.api.get("/api/history" + (id == null ? "" : "?appointmentId=" + id)),
                r -> Ui.rows(table, r));
        return Ui.page(
                "История статусов",
                id == null
                        ? "Доступна история ваших записей, включая архивные"
                        : "История записи № " + id,
                table,
                Ui.button("К списку записей", () -> c.app.show("Записи")));
    }
}
