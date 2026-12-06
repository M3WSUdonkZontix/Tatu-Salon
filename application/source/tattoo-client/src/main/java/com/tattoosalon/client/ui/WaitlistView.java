package com.tattoosalon.client.ui;

import com.fasterxml.jackson.databind.JsonNode;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

import java.util.Map;

public class WaitlistView {
    private final ScreenContext c;

    public WaitlistView(ScreenContext c) {
        this.c = c;
    }

    public Node view() {
        TableView<JsonNode> t = Ui.table();
        Ui.column(t, "Дата", "preferredDate", 100);
        Ui.column(t, "Клиент", "clientName", 150);
        Ui.column(t, "Мастер", "masterName", 150);
        Ui.column(t, "Услуга", "serviceName", 180);
        Ui.column(t, "Статус", r -> Ui.status(Ui.text(r, "status")), 150);
        Ui.column(t, "Предложенное время", r -> Ui.date(Ui.text(r, "offeredTime")), 160);
        Runnable load = () -> c.work(() -> c.api.get("/api/waitlist"), r -> Ui.rows(t, r));
        HBox actions = new HBox(12, Ui.button("Обновить", load));
        if (c.client())
            actions.getChildren()
                    .addAll(
                            Ui.button(
                                    "Принять предложение",
                                    () -> {
                                        JsonNode r = Ui.selected(t);
                                        if (r != null)
                                            c.work(
                                                    () ->
                                                            c.api.post(
                                                                    "/api/waitlist/"
                                                                            + r.path("id").asLong()
                                                                            + "/accept",
                                                                    Map.of()),
                                                    a -> {
                                                        load.run();
                                                        c.success(
                                                                "Предложение принято, запись №"
                                                                        + a.path("id").asText()
                                                                        + " создана");
                                                    });
                                    }),
                            Ui.button("Новая заявка", () -> c.app.show("Записаться")));
        else
            actions.getChildren()
                    .add(
                            Ui.button(
                                    "Предложить время",
                                    () -> {
                                        JsonNode r = Ui.selected(t);
                                        if (r == null) return;
                                        TextField time = Ui.field("ЧЧ:ММ");
                                        time.setText("10:00");
                                        Dialog<ButtonType> d =
                                                Ui.form(
                                                        "Предложение на "
                                                                + Ui.text(r, "preferredDate"),
                                                        "Время сеанса",
                                                        time);
                                        Button save =
                                                (Button)
                                                        d.getDialogPane()
                                                                .lookupButton(ButtonType.OK);
                                        save.addEventFilter(
                                                javafx.event.ActionEvent.ACTION,
                                                e -> {
                                                    e.consume();
                                                    c.work(
                                                            save,
                                                            () ->
                                                                    c.api.post(
                                                                            "/api/waitlist/"
                                                                                    + r.path("id")
                                                                                            .asLong()
                                                                                    + "/offer",
                                                                            Map.of(
                                                                                    "appointmentTime",
                                                                                    Ui.text(
                                                                                                    r,
                                                                                                    "preferredDate")
                                                                                            + "T"
                                                                                            + time
                                                                                                    .getText()
                                                                                            + ":00")),
                                                            x -> {
                                                                d.close();
                                                                load.run();
                                                            });
                                                });
                                        d.showAndWait();
                                    }));
        actions.getChildren()
                .add(
                        Ui.button(
                                "Отменить заявку",
                                () -> {
                                    JsonNode r = Ui.selected(t);
                                    if (r != null && Ui.confirm("Закрыть выбранную заявку?"))
                                        c.work(
                                                () ->
                                                        c.api.delete(
                                                                "/api/waitlist/"
                                                                        + r.path("id").asLong()),
                                                a -> load.run());
                                }));
        load.run();
        return Ui.page(
                "Лист ожидания",
                c.client()
                        ? "Мастер может предложить время на выбранную вами дату. Сеанс"
                                + " подтверждается после принятия"
                        : "Предлагайте клиентам подходящее время; окончательная проверка интервала"
                                + " выполняется при подтверждении",
                t,
                actions);
    }
}
