package com.tattoosalon.client;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

/** Own per-user PostgreSQL instance; never installs or stops Windows services. */
public final class LocalBootstrap {
    private static Process serverProcess;
    private static Path home, pg, pgData;
    private static boolean pgStarted;

    private LocalBootstrap() {}

    public record Result(String apiUrl, String firstLogin) {}

    public static Result start() throws Exception {
        String local = System.getenv("LOCALAPPDATA");
        home =
                Path.of(
                                System.getProperty(
                                        "salon.home",
                                        local == null
                                                ? Path.of(
                                                                System.getProperty("user.home"),
                                                                "TattooSalonAnna_ISP31")
                                                        .toString()
                                                : Path.of(local, "TattooSalonAnna_ISP31")
                                                        .toString()))
                        .toAbsolutePath();
        Path bundle = Path.of(System.getProperty("salon.bundle", ".")).toAbsolutePath();
        pg = bundle.resolve("postgres/bin");
        pgData = home.resolve("database");
        if (!Files.isRegularFile(pg.resolve("initdb.exe")))
            throw new IOException("В комплекте не найдены файлы PostgreSQL");
        Files.createDirectories(home.resolve("logs"));
        Path config = home.resolve("instance.properties");
        Properties values = new Properties();
        boolean fresh = !Files.exists(config);
        if (fresh) {
            if (Files.exists(pgData.resolve("PG_VERSION")))
                throw new IOException(
                        "Конфигурация существующей базы отсутствует. Обратитесь к инструкции"
                                + " восстановления");
            int dbPort = port(), apiPort = port();
            while (apiPort == dbPort) apiPort = port();
            values.setProperty("dbPort", Integer.toString(dbPort));
            values.setProperty("apiPort", Integer.toString(apiPort));
            values.setProperty("ownerPassword", secret());
            values.setProperty("dbPassword", secret());
            values.setProperty("adminPassword", secret());
            try (var out = Files.newOutputStream(config, StandardOpenOption.CREATE_NEW)) {
                values.store(out, "Private instance configuration. Do not publish.");
            }
        } else {
            try (var input = Files.newInputStream(config)) {
                values.load(input);
            }
        }
        Path log = home.resolve("logs/setup.log");
        Map<String, String> ownerEnv = new HashMap<>();
        ownerEnv.put("PGPASSWORD", values.getProperty("ownerPassword"));
        ownerEnv.put("PGCLIENTENCODING", "UTF8");
        if (!Files.exists(pgData.resolve("PG_VERSION"))) {
            Path passwordFile = home.resolve("initdb-password.tmp");
            Files.writeString(
                    passwordFile, values.getProperty("ownerPassword"), StandardCharsets.UTF_8);
            run(
                    List.of(
                            pg.resolve("initdb.exe").toString(),
                            "-D",
                            pgData.toString(),
                            "--username=salon_owner",
                            "--pwfile=" + passwordFile,
                            "--auth=scram-sha-256",
                            "--encoding=UTF8",
                            "--locale=C"),
                    Map.of(),
                    null,
                    log,
                    true);
            Files.deleteIfExists(passwordFile);
        }
        if (!Files.readString(pgData.resolve("PG_VERSION")).trim().equals("18"))
            throw new IOException(
                    "Нужен PostgreSQL 18. Автоматическое изменение существующей БД не выполняется");
        int pgStatus =
                run(
                        List.of(
                                pg.resolve("pg_ctl.exe").toString(),
                                "status",
                                "-D",
                                pgData.toString()),
                        Map.of(),
                        null,
                        log,
                        false);
        if (pgStatus != 0) {
            run(
                    List.of(
                            pg.resolve("pg_ctl.exe").toString(),
                            "start",
                            "-w",
                            "-t",
                            "30",
                            "-D",
                            pgData.toString(),
                            "-l",
                            home.resolve("logs/postgres.log").toString(),
                            "-o",
                            "-h 127.0.0.1 -p " + values.getProperty("dbPort")),
                    Map.of(),
                    null,
                    log,
                    true);
            pgStarted = true;
        }
        List<String> sql =
                new ArrayList<>(
                        List.of(
                                pg.resolve("psql.exe").toString(),
                                "-X",
                                "-v",
                                "ON_ERROR_STOP=1",
                                "-h",
                                "127.0.0.1",
                                "-p",
                                values.getProperty("dbPort"),
                                "-U",
                                "salon_owner",
                                "-d",
                                "postgres"));
        String commands =
                "DO $$ BEGIN IF NOT EXISTS(SELECT 1 FROM pg_roles WHERE rolname='salon_app') THEN"
                    + " CREATE ROLE salon_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD '"
                        + values.getProperty("dbPassword")
                        + "'; END IF; END $$;\n"
                        + "SELECT 'CREATE DATABASE tattoo_salon OWNER salon_app' WHERE NOT"
                        + " EXISTS(SELECT 1 FROM pg_database WHERE"
                        + " datname='tattoo_salon')\\gexec\n";
        run(sql, ownerEnv, commands, log, true);
        String api = "http://127.0.0.1:" + values.getProperty("apiPort");
        if (!healthy(api)) {
            Map<String, String> env = new HashMap<>();
            env.put(
                    "SALON_DB_URL",
                    "jdbc:postgresql://127.0.0.1:"
                            + values.getProperty("dbPort")
                            + "/tattoo_salon");
            env.put("SALON_DB_USER", "salon_app");
            env.put("SALON_DB_PASSWORD", values.getProperty("dbPassword"));
            env.put("SALON_SERVER_PORT", values.getProperty("apiPort"));
            env.put("SALON_SERVER_ADDRESS", "127.0.0.1");
            env.put("SALON_DATA_DIR", home.resolve("server").toString());
            env.put("SALON_BOOTSTRAP_USER", "admin");
            env.put("SALON_BOOTSTRAP_PASSWORD", values.getProperty("adminPassword"));
            env.put("SALON_LOAD_DEMO", "true");
            ProcessBuilder process =
                    new ProcessBuilder(
                            Path.of(System.getProperty("java.home"), "bin/java.exe").toString(),
                            "-jar",
                            bundle.resolve("server/tattoo-server-1.0.0.jar").toString());
            process.environment().putAll(env);
            process.directory(home.toFile());
            process.redirectErrorStream(true);
            process.redirectOutput(
                    ProcessBuilder.Redirect.appendTo(
                            home.resolve("logs/server-console.log").toFile()));
            serverProcess = process.start();
            long deadline = System.nanoTime() + Duration.ofSeconds(45).toNanos();
            while (!healthy(api)) {
                if (!serverProcess.isAlive())
                    throw new IOException(
                            "Сервер завершился. Проверьте logs/server-console.log в папке данных"
                                    + " приложения");
                if (System.nanoTime() > deadline)
                    throw new IOException(
                            "Сервер не ответил за 45 секунд. Проверьте журнал запуска");
                Thread.sleep(250);
            }
        }
        String first = null;
        if (!Files.exists(home.resolve("FIRST_LOGIN.txt"))) {
            first =
                    "Ваш локальный экземпляр готов.\n\nАдминистратор: admin\nПароль: "
                            + values.getProperty("adminPassword")
                            + "\n\n"
                            + "Данные сохранены в FIRST_LOGIN.txt в папке данных приложения."
                            + " Учебные аккаунты — в server/DEMO_ACCOUNTS.txt.";
            Files.writeString(home.resolve("FIRST_LOGIN.txt"), first, StandardCharsets.UTF_8);
        }
        return new Result(api, first);
    }

    private static int port() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private static String secret() {
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static boolean healthy(String url) {
        try {
            HttpClient client =
                    HttpClient.newBuilder().connectTimeout(Duration.ofMillis(700)).build();
            HttpResponse<String> response =
                    client.send(
                            HttpRequest.newBuilder(URI.create(url + "/api/health"))
                                    .timeout(Duration.ofSeconds(1))
                                    .GET()
                                    .build(),
                            HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200
                    && response.body().contains("\"databaseReady\":true");
        } catch (Exception ex) {
            return false;
        }
    }

    private static int run(
            List<String> args,
            Map<String, String> env,
            String input,
            Path log,
            boolean requireSuccess)
            throws Exception {
        ProcessBuilder builder = new ProcessBuilder(args);
        builder.environment().putAll(env);
        builder.redirectErrorStream(true);
        builder.redirectOutput(ProcessBuilder.Redirect.appendTo(log.toFile()));
        Process process = builder.start();
        if (input != null) process.getOutputStream().write(input.getBytes(StandardCharsets.UTF_8));
        process.getOutputStream().close();
        if (!process.waitFor(45, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IOException("Превышено время подготовки локальной базы");
        }
        if (requireSuccess && process.exitValue() != 0)
            throw new IOException(
                    "Не удалось подготовить локальный экземпляр. Проверьте logs/setup.log");
        return process.exitValue();
    }

    public static void stop() {
        if (serverProcess != null) {
            serverProcess.destroy();
            try {
                if (!serverProcess.waitFor(4, TimeUnit.SECONDS)) serverProcess.destroyForcibly();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
        if (pgStarted && pg != null) {
            try {
                run(
                        List.of(
                                pg.resolve("pg_ctl.exe").toString(),
                                "stop",
                                "-m",
                                "fast",
                                "-w",
                                "-D",
                                pgData.toString()),
                        Map.of(),
                        null,
                        home.resolve("logs/setup.log"),
                        false);
            } catch (Exception ex) {
                System.err.println("Local database shutdown needs checking in the application log");
            }
        }
    }
}
