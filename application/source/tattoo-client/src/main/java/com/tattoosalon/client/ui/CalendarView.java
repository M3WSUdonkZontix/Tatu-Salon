package com.tattoosalon.client.ui;

import com.fasterxml.jackson.databind.JsonNode;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class CalendarView {
    private final ScreenContext c;

    public CalendarView(ScreenContext c) {
        this.c = c;
    }

    public Node view() {
        ComboBox<Ui.Choice> master = new ComboBox<>();
        DatePicker date = new DatePicker(LocalDate.now().plusDays(1));
        HBox grid = new HBox(5);
        grid.getStyleClass().add("calendar");
        Runnable load =
                () -> {
                    if (master.getValue() == null || date.getValue() == null) return;
                    long masterId = master.getValue().id();
                    LocalDate first = date.getValue().with(java.time.DayOfWeek.MONDAY);
                    c.work(
                            () -> {
                                List<JsonNode> days = new ArrayList<>();
                                for (int i = 0; i < 7; i++)
                                    days.add(
                                            c.api.get(
                                                    "/api/masters/"
                                                            + masterId
                                                            + "/calendar?date="
                                                            + first.plusDays(i)));
                                return days;
                            },
                            days -> {
                                grid.getChildren().clear();
                                VBox hours = new VBox(4, Ui.label("Время", "muted"));
                                hours.setPrefWidth(58);
                                for (int i = 0; i < 20; i++) {
                                    Label hour =
                                            new Label(
                                                    LocalTime.of(10, 0)
                                                            .plusMinutes(30L * i)
                                                            .toString());
                                    hour.setMinHeight(25);
                                    hours.getChildren().add(hour);
                                }
                                grid.getChildren().add(hours);
                                for (int i = 0; i < 7; i++) {
                                    LocalDate day = first.plusDays(i);
                                    VBox column =
                                            new VBox(
                                                    4,
                                                    Ui.label(
                                                            day.format(
                                                                    DateTimeFormatter.ofPattern(
                                                                            "dd.MM EEE",
                                                                            java.util.Locale
                                                                                    .forLanguageTag(
                                                                                            "ru"))),
                                                            "muted"));
                                    HBox.setHgrow(column, Priority.ALWAYS);
                                    column.setMinWidth(85);
                                    for (int slot = 0; slot < 20; slot++) {
                                        LocalTime time =
                                                LocalTime.of(10, 0).plusMinutes(30L * slot);
                                        LocalDateTime start = day.atTime(time),
                                                end = start.plusMinutes(30);
                                        boolean busy = false;
                                        for (JsonNode r : days.get(i)) {
                                            if (start.isBefore(
                                                            LocalDateTime.parse(
                                                                    Ui.text(r, "endTime")))
                                                    && end.isAfter(
                                                            LocalDateTime.parse(
                                                                    Ui.text(r, "appointmentTime"))))
                                                busy = true;
                                        }
                                        if (busy) {
                                            Label block = Ui.label("Занято", "busy-slot");
                                            block.setMinHeight(25);
                                            block.setMaxWidth(Double.MAX_VALUE);
                                            column.getChildren().add(block);
                                        } else {
                                            Button free =
                                                    Ui.button(
                                                            "",
                                                            () ->
                                                                    c.app.openBooking(
                                                                            masterId,
                                                                            day,
                                                                            time.toString()));
                                            free.getStyleClass().add("free-slot");
                                            free.setMinHeight(25);
                                            free.setMaxWidth(Double.MAX_VALUE);
                                            free.setTooltip(
                                                    new Tooltip(day + " " + time + " — свободно"));
                                            free.setDisable(
                                                    !c.client() || !day.isAfter(LocalDate.now()));
                                            column.getChildren().add(free);
                                        }
                                    }
                                    grid.getChildren().add(column);
                                }
                            });
                };
        c.work(
                () -> c.api.get("/api/masters"),
                r -> {
                    Ui.choices(
                            master,
                            r,
                            x -> Ui.text(x, "fullName") + " · " + Ui.text(x, "city"),
                            false);
                    if (c.master()) Ui.choose(master, c.user.path("masterId").asLong());
                    load.run();
                });
        master.setOnAction(e -> load.run());
        date.setOnAction(e -> load.run());
        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return Ui.page(
                "Календарь мастера",
                "Красным отмечены занятые интервалы. Длительность выбранной услуги проверяется при"
                        + " записи",
                new HBox(
                        12,
                        master,
                        Ui.button("← Неделя", () -> date.setValue(date.getValue().minusWeeks(1))),
                        date,
                        Ui.button("Неделя →", () -> date.setValue(date.getValue().plusWeeks(1))),
                        Ui.button("Обновить", load)),
                scroll);
    }
}
