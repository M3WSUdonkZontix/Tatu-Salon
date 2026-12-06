package com.tattoosalon.client.ui;

import com.fasterxml.jackson.databind.JsonNode;
import com.tattoosalon.client.api.ApiClient;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

public class CatalogView {
    private final ScreenContext c;

    public CatalogView(ScreenContext c) {
        this.c = c;
    }

    public Node masters() {
        TextField search = Ui.field("Имя или специализация");
        search.setPrefWidth(360);
        TableView<JsonNode> table = Ui.table();
        Ui.column(table, "Мастер", "fullName", 210);
        Ui.column(table, "Специализация", "specialization", 230);
        Ui.column(table, "Стаж", r -> Ui.text(r, "experience") + " лет", 80);
        Ui.column(table, "Филиал", "city", 120);
        Ui.column(table, "Рейтинг", "rating", 80);
        Runnable load =
                () ->
                        c.work(
                                () ->
                                        c.api.get(
                                                "/api/masters?search="
                                                        + ApiClient.q(search.getText())),
                                r -> Ui.rows(table, r));
        search.setOnAction(e -> load.run());
        HBox actions = new HBox(12);
        if (c.admin()) {
            actions.getChildren()
                    .addAll(
                            Ui.button("Добавить мастера", () -> masterForm(null, load)),
                            Ui.button(
                                    "Изменить",
                                    () -> {
                                        JsonNode r = Ui.selected(table);
                                        if (r != null) masterForm(r, load);
                                    }),
                            Ui.button("Удалить", () -> remove(table, "/api/admin/masters/", load)));
        } else if (c.client())
            actions.getChildren()
                    .add(
                            Ui.button(
                                    "Записаться к мастеру",
                                    () -> {
                                        JsonNode r = Ui.selected(table);
                                        if (r != null)
                                            c.app.openBooking(r.path("id").asLong(), null, null);
                                    }));
        load.run();
        return Ui.page(
                "Мастера",
                "Найдите специалиста по имени или направлению работы",
                new HBox(12, search, Ui.button("Найти", load)),
                table,
                actions);
    }

    private void remove(TableView<JsonNode> table, String path, Runnable load) {
        JsonNode r = Ui.selected(table);
        if (r != null
                && Ui.confirm(
                        "Удалить выбранную запись? Связанные данные могут запрещать удаление."))
            c.work(() -> c.api.delete(path + r.path("id").asLong()), x -> load.run());
    }

    private void masterForm(JsonNode row, Runnable load) {
        c.work(
                () -> c.api.get("/api/salons"),
                salons -> {
                    TextField name = Ui.field("ФИО"),
                            spec = Ui.field("Направление"),
                            experience = Ui.field("Лет"),
                            phone = Ui.field("Телефон"),
                            login = Ui.field("Логин нового мастера");
                    PasswordField password = new PasswordField();
                    ComboBox<Ui.Choice> branch = new ComboBox<>();
                    Ui.choices(branch, salons, r -> Ui.text(r, "city"), false);
                    experience.setText("0");
                    if (row != null) {
                        name.setText(Ui.text(row, "fullName"));
                        spec.setText(Ui.text(row, "specialization"));
                        experience.setText(Ui.text(row, "experience"));
                        phone.setText(Ui.text(row, "phone"));
                        Ui.choose(branch, row.path("salonId").asLong());
                        login.setDisable(true);
                        password.setDisable(true);
                    }
                    Dialog<ButtonType> d =
                            Ui.form(
                                    row == null ? "Новый мастер" : "Редактирование мастера",
                                    "ФИО",
                                    name,
                                    "Специализация",
                                    spec,
                                    "Стаж, лет",
                                    experience,
                                    "Телефон",
                                    phone,
                                    "Филиал",
                                    branch,
                                    "Логин (при создании)",
                                    login,
                                    "Пароль (при создании)",
                                    password);
                    Button save = (Button) d.getDialogPane().lookupButton(ButtonType.OK);
                    save.addEventFilter(
                            javafx.event.ActionEvent.ACTION,
                            e -> {
                                e.consume();
                                try {
                                    Map<String, Object> body = new HashMap<>();
                                    body.put("fullName", name.getText());
                                    body.put("specialization", spec.getText());
                                    body.put("experience", Ui.integer(experience, "Стаж"));
                                    body.put("phone", phone.getText());
                                    body.put("salonId", branch.getValue().id());
                                    body.put("username", login.getText());
                                    body.put("password", password.getText());
                                    c.work(
                                            save,
                                            () ->
                                                    row == null
                                                            ? c.api.post("/api/admin/masters", body)
                                                            : c.api.put(
                                                                    "/api/admin/masters/"
                                                                            + row.path("id")
                                                                                    .asLong(),
                                                                    body),
                                            r -> {
                                                d.close();
                                                load.run();
                                            });
                                } catch (IllegalArgumentException ex) {
                                    Ui.info(ex.getMessage());
                                }
                            });
                    d.showAndWait();
                });
    }

    public Node services() {
        TextField search = Ui.field("Название услуги");
        ComboBox<Ui.Choice> category = new ComboBox<>();
        TableView<JsonNode> table = Ui.table();
        Ui.column(table, "Услуга", "name", 260);
        Ui.column(table, "Категория", "categoryName", 220);
        Ui.column(table, "Цена", r -> Ui.text(r, "basePrice") + " ₽", 100);
        Ui.column(table, "Длительность", r -> Ui.text(r, "durationMinutes") + " мин.", 120);
        Ui.column(table, "Сложность", "complexity", 80);
        Runnable load =
                () -> {
                    String filter =
                            category.getValue() == null || category.getValue().id() == 0
                                    ? ""
                                    : "&categoryId=" + category.getValue().id();
                    c.work(
                            () ->
                                    c.api.get(
                                            "/api/services?search="
                                                    + ApiClient.q(search.getText())
                                                    + filter),
                            r -> Ui.rows(table, r));
                };
        c.work(
                () -> c.api.get("/api/categories"),
                r -> {
                    Ui.choices(category, r, x -> Ui.text(x, "name"), true);
                    load.run();
                });
        search.setOnAction(e -> load.run());
        HBox actions = new HBox(12);
        if (c.admin())
            actions.getChildren()
                    .addAll(
                            Ui.button("Добавить услугу", () -> serviceForm(null, load)),
                            Ui.button(
                                    "Изменить",
                                    () -> {
                                        JsonNode r = Ui.selected(table);
                                        if (r != null) serviceForm(r, load);
                                    }),
                            Ui.button(
                                    "Удалить", () -> remove(table, "/api/admin/services/", load)));
        return Ui.page(
                "Услуги и стоимость",
                "Цена фиксируется в записи; изменения прайса не меняют уже созданные сеансы",
                new HBox(12, search, category, Ui.button("Найти", load)),
                table,
                actions);
    }

    private void serviceForm(JsonNode row, Runnable load) {
        c.work(
                () -> c.api.get("/api/categories"),
                categories -> {
                    ComboBox<Ui.Choice> cat = new ComboBox<>();
                    Ui.choices(cat, categories, r -> Ui.text(r, "name"), false);
                    TextField name = Ui.field("Название"),
                            price = Ui.field("Рубли"),
                            complexity = Ui.field("1–5"),
                            duration = Ui.field("Кратно 30");
                    complexity.setText("1");
                    duration.setText("60");
                    if (row != null) {
                        name.setText(Ui.text(row, "name"));
                        price.setText(Ui.text(row, "basePrice"));
                        complexity.setText(Ui.text(row, "complexity"));
                        duration.setText(Ui.text(row, "durationMinutes"));
                        Ui.choose(cat, row.path("categoryId").asLong());
                    }
                    Dialog<ButtonType> d =
                            Ui.form(
                                    row == null ? "Новая услуга" : "Изменить услугу",
                                    "Название",
                                    name,
                                    "Категория",
                                    cat,
                                    "Цена, ₽",
                                    price,
                                    "Сложность",
                                    complexity,
                                    "Длительность, мин.",
                                    duration);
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
                                                    "categoryId",
                                                    cat.getValue().id(),
                                                    "basePrice",
                                                    new BigDecimal(
                                                            price.getText().replace(',', '.')),
                                                    "complexity",
                                                    Ui.integer(complexity, "Сложность"),
                                                    "durationMinutes",
                                                    Ui.integer(duration, "Длительность"));
                                    c.work(
                                            save,
                                            () ->
                                                    row == null
                                                            ? c.api.post(
                                                                    "/api/admin/services", body)
                                                            : c.api.put(
                                                                    "/api/admin/services/"
                                                                            + row.path("id")
                                                                                    .asLong(),
                                                                    body),
                                            r -> {
                                                d.close();
                                                load.run();
                                            });
                                } catch (Exception ex) {
                                    Ui.info("Проверьте цену, длительность и сложность");
                                }
                            });
                    d.showAndWait();
                });
    }

    public Node categories() {
        TableView<JsonNode> table = Ui.table();
        Ui.column(table, "Категория", "name", 500);
        Runnable load = () -> c.work(() -> c.api.get("/api/categories"), r -> Ui.rows(table, r));
        java.util.function.Consumer<JsonNode> edit =
                row -> {
                    TextField name = Ui.field("Название категории");
                    if (row != null) name.setText(Ui.text(row, "name"));
                    Dialog<ButtonType> d = Ui.form("Категория услуг", "Название", name);
                    Button save = (Button) d.getDialogPane().lookupButton(ButtonType.OK);
                    save.addEventFilter(
                            javafx.event.ActionEvent.ACTION,
                            e -> {
                                e.consume();
                                c.work(
                                        save,
                                        () ->
                                                row == null
                                                        ? c.api.post(
                                                                "/api/admin/categories",
                                                                Map.of("name", name.getText()))
                                                        : c.api.put(
                                                                "/api/admin/categories/"
                                                                        + row.path("id").asLong(),
                                                                Map.of("name", name.getText())),
                                        r -> {
                                            d.close();
                                            load.run();
                                        });
                            });
                    d.showAndWait();
                };
        load.run();
        return Ui.page(
                "Категории услуг",
                "Удалить категорию можно после переноса или удаления связанных услуг",
                table,
                new HBox(
                        12,
                        Ui.button("Добавить", () -> edit.accept(null)),
                        Ui.button(
                                "Изменить",
                                () -> {
                                    JsonNode r = Ui.selected(table);
                                    if (r != null) edit.accept(r);
                                }),
                        Ui.button("Удалить", () -> remove(table, "/api/admin/categories/", load))));
    }
}
