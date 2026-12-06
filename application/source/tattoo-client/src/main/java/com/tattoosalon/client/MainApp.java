package com.tattoosalon.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.tattoosalon.client.api.ApiClient;
import com.tattoosalon.client.ui.AppointmentsView;
import com.tattoosalon.client.ui.BookingView;
import com.tattoosalon.client.ui.CalendarView;
import com.tattoosalon.client.ui.CatalogView;
import com.tattoosalon.client.ui.MapView;
import com.tattoosalon.client.ui.PortfolioView;
import com.tattoosalon.client.ui.ScreenContext;
import com.tattoosalon.client.ui.Ui;
import com.tattoosalon.client.ui.WaitlistView;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainApp extends Application {
    private final ExecutorService executor =
            Executors.newFixedThreadPool(
                    4,
                    r -> {
                        Thread t = new Thread(r, "salon-network");
                        t.setDaemon(true);
                        return t;
                    });
    private final BorderPane root = new BorderPane();
    private final Label message = new Label();
    private final ProgressIndicator progress = new ProgressIndicator();
    private final Map<String, Button> navigation = new LinkedHashMap<>();
    private ApiClient api;
    private ScreenContext context;
    private Stage stage;
    private int pending;

    public ExecutorService executor() {
        return executor;
    }

    @Override
    public void start(Stage primary) {
        stage = primary;
        String requestedServer =
                getParameters() == null ? null : getParameters().getNamed().get("server");
        api =
                new ApiClient(
                        requestedServer == null
                                ? System.getProperty("salon.api.url", "http://127.0.0.1:18083")
                                : requestedServer);
        progress.setMaxSize(20, 20);
        progress.setVisible(false);
        message.getStyleClass().add("status-message");
        HBox status = new HBox(12, progress, message);
        status.getStyleClass().add("status-bar");
        status.setPadding(new Insets(9, 24, 9, 24));
        root.setBottom(status);
        Scene scene = new Scene(root, 1360, 860);
        scene.getStylesheets().add(getClass().getResource("/css/salon.css").toExternalForm());
        stage.setScene(scene);
        stage.setMinWidth(1080);
        stage.setMinHeight(720);
        stage.setTitle("Тату-салон Анны | учебный проект");
        login("");
        stage.show();
        // The packaged build supplies local bootstrap resources; development connects to an
        // explicitly started server.
        if (Boolean.getBoolean("salon.local.bootstrap") && requestedServer == null) {
            bootLocal();
        }
    }

    private void bootLocal() {
        root.setCenter(
                Ui.page(
                        "Подготовка первого запуска",
                        "Создаём ваш локальный экземпляр приложения…",
                        new ProgressIndicator()));
        executor.execute(
                () -> {
                    try {
                        LocalBootstrap.Result result = LocalBootstrap.start();
                        Platform.runLater(
                                () -> {
                                    api = new ApiClient(result.apiUrl());
                                    login("");
                                    if (result.firstLogin() != null) Ui.info(result.firstLogin());
                                });
                    } catch (Exception ex) {
                        Platform.runLater(
                                () -> {
                                    login("");
                                    message(
                                            "Не удалось запустить локальный сервер: "
                                                    + ex.getMessage(),
                                            true);
                                });
                    }
                });
    }

    public void busy(int delta) {
        pending = Math.max(0, pending + delta);
        progress.setVisible(pending > 0);
    }

    public void message(String text, boolean error) {
        message.setText(text == null ? "Ошибка операции" : text);
        message.setStyle(error ? "-fx-text-fill:#f19c97" : "-fx-text-fill:#a8c9b0");
    }

    public void login(String username) {
        root.setLeft(null);
        root.setTop(null);
        navigation.clear();
        context = null;
        Label brand = Ui.label("TATTOO\nSTUDIO", "login-brand");
        Label intro = Ui.label("Личное пространство\nвашей студии", "login-intro");
        VBox left =
                new VBox(
                        28,
                        brand,
                        intro,
                        Ui.label(
                                "Запись на сеанс. Работы мастеров.\n"
                                        + "Расписание и история посещений.",
                                "muted"),
                        Ui.label("ЭНГЕЛЬС  /  САРАТОВ\nУчебные филиалы", "eyebrow"));
        left.setPadding(new Insets(65));
        left.setPrefWidth(540);
        left.getStyleClass().add("login-aside");
        TextField user = Ui.field("Логин");
        user.setText(username);
        PasswordField password = new PasswordField();
        password.setPromptText("Пароль");
        Button enter = new Button("Войти в студию");
        enter.getStyleClass().add("primary");
        enter.setMaxWidth(Double.MAX_VALUE);
        ScreenContext guest = new ScreenContext(this, api, ApiClient.JSON.createObjectNode());
        enter.setOnAction(
                e ->
                        guest.work(
                                enter,
                                () ->
                                        api.post(
                                                "/api/auth/login",
                                                Map.of(
                                                        "username",
                                                        user.getText(),
                                                        "password",
                                                        password.getText())),
                                auth -> {
                                    password.clear();
                                    authenticated(auth);
                                }));
        password.setOnAction(enter.getOnAction());
        Button register = Ui.button("Создать аккаунт клиента", () -> register(user.getText()));
        register.getStyleClass().add("link-button");
        Button settings = Ui.button("Подключение к серверу", this::connectionSettings);
        settings.getStyleClass().add("link-button");
        VBox fields =
                new VBox(
                        16,
                        Ui.label("ДОБРО ПОЖАЛОВАТЬ", "eyebrow"),
                        Ui.label("Вход в аккаунт", "page-title"),
                        Ui.label("Продолжите работу со своими записями", "muted"),
                        user,
                        password,
                        enter,
                        register,
                        settings);
        fields.setMaxWidth(365);
        fields.setAlignment(Pos.CENTER_LEFT);
        HBox right = new HBox(fields);
        right.setAlignment(Pos.CENTER);
        HBox.setHgrow(right, Priority.ALWAYS);
        HBox page = new HBox(left, right);
        root.setCenter(page);
        message("", false);
    }

    private void register(String username) {
        TextField name = Ui.field("Фамилия и имя"),
                phone = Ui.field("+7…"),
                email = Ui.field("Необязательно"),
                user = Ui.field("Латинские буквы, цифры и _");
        user.setText(username);
        PasswordField pass = new PasswordField();
        pass.setPromptText("От 8 символов");
        Dialog<ButtonType> d =
                Ui.form(
                        "Регистрация клиента",
                        "ФИО",
                        name,
                        "Телефон",
                        phone,
                        "Email",
                        email,
                        "Логин",
                        user,
                        "Пароль",
                        pass);
        Button save = (Button) d.getDialogPane().lookupButton(ButtonType.OK);
        save.setText("Зарегистрироваться");
        save.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                e -> {
                    e.consume();
                    new ScreenContext(this, api, ApiClient.JSON.createObjectNode())
                            .work(
                                    save,
                                    () ->
                                            api.post(
                                                    "/api/auth/register",
                                                    Map.of(
                                                            "fullName",
                                                            name.getText(),
                                                            "phone",
                                                            phone.getText(),
                                                            "email",
                                                            email.getText(),
                                                            "username",
                                                            user.getText(),
                                                            "password",
                                                            pass.getText())),
                                    r -> {
                                        d.close();
                                        pass.clear();
                                        login(user.getText());
                                        message("Аккаунт создан. Теперь можно войти", false);
                                    });
                });
        d.showAndWait();
    }

    public void authenticated(JsonNode auth) {
        api.token(auth.path("token").asText());
        context = new ScreenContext(this, api, auth.path("user"));
        VBox menu = new VBox(7);
        menu.getStyleClass().add("sidebar");
        menu.setPadding(new Insets(28, 18, 24, 18));
        menu.setPrefWidth(235);
        menu.getChildren()
                .addAll(
                        Ui.label("TATTOO\nSTUDIO", "brand"),
                        Ui.label("ПРОСТРАНСТВО СТУДИИ", "menu-caption"));
        nav(menu, "Обзор");
        if (context.client()) nav(menu, "Записаться");
        nav(menu, "Записи");
        nav(menu, "Календарь");
        nav(menu, "Мастера");
        nav(menu, "Услуги");
        if (context.admin()) nav(menu, "Категории");
        nav(menu, "Портфолио");
        nav(menu, "Отзывы");
        nav(menu, "Лист ожидания");
        nav(menu, "История");
        nav(menu, "Карта салонов");
        javafx.scene.layout.Region space = new javafx.scene.layout.Region();
        VBox.setVgrow(space, Priority.ALWAYS);
        menu.getChildren().add(space);
        Button logout =
                Ui.button(
                        "Выйти из аккаунта",
                        () ->
                                context.work(
                                        () -> api.post("/api/auth/logout", Map.of()),
                                        r -> {
                                            api.token(null);
                                            login("");
                                        }));
        logout.getStyleClass().add("nav-button");
        menu.getChildren().add(logout);
        root.setLeft(menu);
        String role = context.admin() ? "Администратор" : context.master() ? "Мастер" : "Клиент";
        Label caption = Ui.label("Лосевская Анна · ИСП-31 · учебный проект", "muted");
        javafx.scene.layout.Region gap = new javafx.scene.layout.Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox top =
                new HBox(
                        20,
                        caption,
                        gap,
                        Ui.label(
                                Ui.text(context.user, "fullName") + "  /  " + role,
                                "account-label"));
        top.setPadding(new Insets(17, 28, 17, 28));
        top.getStyleClass().add("top-bar");
        root.setTop(top);
        show("Обзор");
    }

    private void nav(VBox menu, String title) {
        Button b = Ui.button(title, () -> show(title));
        b.setMaxWidth(Double.MAX_VALUE);
        b.getStyleClass().add("nav-button");
        menu.getChildren().add(b);
        navigation.put(title, b);
    }

    public void content(String key, Node view) {
        navigation.forEach(
                (name, b) -> {
                    b.getStyleClass().remove("active");
                    if (name.equals(key)) b.getStyleClass().add("active");
                });
        root.setCenter(view);
        message("", false);
    }

    public void openBooking(Long master, LocalDate date, String time) {
        content("Записаться", new BookingView(context).view(master, date, time));
    }

    public void show(String name) {
        if (context == null) return;
        switch (name) {
            case "Обзор" -> overview();
            case "Записаться" -> openBooking(null, null, null);
            case "Записи" -> content(name, new AppointmentsView(context).view());
            case "Календарь" -> content(name, new CalendarView(context).view());
            case "Мастера" -> content(name, new CatalogView(context).masters());
            case "Услуги" -> content(name, new CatalogView(context).services());
            case "Категории" -> content(name, new CatalogView(context).categories());
            case "Портфолио" -> content(name, new PortfolioView(context).view());
            case "Отзывы" -> content(name, new PortfolioView(context).reviews());
            case "Лист ожидания" -> content(name, new WaitlistView(context).view());
            case "История" -> content(name, new AppointmentsView(context).history(null));
            case "Карта салонов" -> content(name, new MapView(context).view());
            default -> throw new IllegalArgumentException(name);
        }
    }

    private void overview() {
        VBox cards = new VBox(12);
        javafx.scene.control.ScrollPane scroll = new javafx.scene.control.ScrollPane(cards);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        VBox page =
                Ui.page(
                        context.admin()
                                ? "Рабочее пространство студии"
                                : context.master()
                                        ? "Ваше расписание начинается здесь"
                                        : "Всё для следующего сеанса",
                        "Записи, мастера и работы студии — в одном пространстве",
                        scroll);
        content("Обзор", page);
        context.work(
                () ->
                        api.get(
                                "/api/appointments?from="
                                        + LocalDate.now()
                                        + "&to="
                                        + LocalDate.now().plusMonths(3)),
                rows -> {
                    long confirmed =
                            java.util.stream.StreamSupport.stream(rows.spliterator(), false)
                                    .filter(r -> "CONFIRMED".equals(Ui.text(r, "status")))
                                    .count();
                    Label count =
                            Ui.label(
                                    confirmed == 0
                                            ? "Ближайших сеансов пока нет"
                                            : "Подтверждённые записи на три месяца: " + confirmed,
                                    "section-title");
                    cards.getChildren().add(count);
                    int shown = 0;
                    for (JsonNode r : rows) {
                        if (!"CONFIRMED".equals(Ui.text(r, "status")) || shown++ >= 3) continue;
                        VBox card =
                                new VBox(
                                        10,
                                        Ui.label(Ui.text(r, "serviceName"), "section-title"),
                                        Ui.label(
                                                Ui.date(Ui.text(r, "appointmentTime"))
                                                        + " — "
                                                        + Ui.date(Ui.text(r, "endTime"))
                                                                .substring(11),
                                                "accent-text"),
                                        Ui.label(
                                                Ui.text(r, "masterName")
                                                        + " · "
                                                        + Ui.text(r, "city"),
                                                "muted"));
                        card.getStyleClass().add("card");
                        cards.getChildren().add(card);
                    }
                    Button action =
                            Ui.button(
                                    context.client()
                                            ? "Выбрать мастера и время"
                                            : "Открыть расписание",
                                    () -> show(context.client() ? "Записаться" : "Календарь"));
                    action.getStyleClass().add("primary");
                    cards.getChildren().add(action);
                    VBox branches =
                            new VBox(
                                    10,
                                    Ui.label("Два города — одна студия", "section-title"),
                                    Ui.label(
                                            "Учебные филиалы в Энгельсе и Саратове.\n"
                                                    + "Точки на карте являются демонстрационными.",
                                            "muted"),
                                    Ui.button(
                                            "Посмотреть карту салонов",
                                            () -> show("Карта салонов")));
                    branches.getStyleClass().add("card");
                    cards.getChildren().add(branches);
                });
    }

    private void connectionSettings() {
        TextField url = Ui.field("https://ваш-сервер");
        url.setText(api.base());
        Dialog<ButtonType> d = Ui.form("Подключение", "Адрес сервера", url);
        if (d.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                api = new ApiClient(url.getText().trim());
                login("");
                message("Адрес изменён для текущего запуска", false);
            } catch (IllegalArgumentException ex) {
                message(ex.getMessage(), true);
            }
        }
    }

    @Override
    public void stop() {
        executor.shutdownNow();
        LocalBootstrap.stop();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
