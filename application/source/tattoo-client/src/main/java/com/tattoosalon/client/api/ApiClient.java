package com.tattoosalon.client.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

public class ApiClient {
    public static final ObjectMapper JSON = new ObjectMapper();
    private final HttpClient http =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private final String base;
    private volatile String token;

    public ApiClient(String base) {
        URI uri = URI.create(base);
        if (uri.getHost() == null
                || (!"https".equals(uri.getScheme())
                        && !("http".equals(uri.getScheme())
                                && java.util.List.of("localhost", "127.0.0.1", "[::1]")
                                        .contains(uri.getHost()))))
            throw new IllegalArgumentException("Для удалённого сервера нужен HTTPS");
        this.base = base.replaceAll("/$", "");
    }

    public String base() {
        return base;
    }

    public void token(String value) {
        token = value;
    }

    public JsonNode get(String path) {
        return call("GET", path, null);
    }

    public JsonNode post(String path, Object body) {
        return call("POST", path, body);
    }

    public JsonNode put(String path, Object body) {
        return call("PUT", path, body);
    }

    public JsonNode delete(String path) {
        return call("DELETE", path, null);
    }

    public JsonNode call(String method, String path, Object body) {
        try {
            byte[] bytes = body == null ? new byte[0] : JSON.writeValueAsBytes(body);
            HttpRequest.Builder builder = request(path).header("Content-Type", "application/json");
            HttpRequest req =
                    builder.method(
                                    method,
                                    body == null
                                            ? HttpRequest.BodyPublishers.noBody()
                                            : HttpRequest.BodyPublishers.ofByteArray(bytes))
                            .build();
            HttpResponse<byte[]> response;
            try {
                response = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
            } catch (IOException ex) {
                if (!method.equals("GET")) throw ex;
                response = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
            }
            return decode(response);
        } catch (IOException ex) {
            throw new ApiException("Сервер недоступен. Проверьте подключение и повторите действие");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException("Операция отменена");
        }
    }

    public byte[] image(long id) {
        try {
            HttpResponse<byte[]> r =
                    http.send(
                            request("/api/sketches/" + id + "/image").GET().build(),
                            HttpResponse.BodyHandlers.ofByteArray());
            if (r.statusCode() != 200) {
                decode(r);
            }
            return r.body();
        } catch (IOException ex) {
            throw new ApiException("Изображение не загрузилось");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException("Операция отменена");
        }
    }

    public JsonNode upload(Path file, String title) {
        try {
            if (Files.size(file) > 5242880)
                throw new ApiException("Файл должен быть не больше 5 МБ");
            byte[] body = Files.readAllBytes(file);
            String type =
                    file.getFileName().toString().toLowerCase().endsWith(".png")
                            ? "image/png"
                            : "image/jpeg";
            return decode(
                    http.send(
                            request("/api/sketches?title=" + q(title))
                                    .header("Content-Type", type)
                                    .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                                    .build(),
                            HttpResponse.BodyHandlers.ofByteArray()));
        } catch (IOException ex) {
            throw new ApiException("Не удалось прочитать или загрузить изображение");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException("Операция отменена");
        }
    }

    private HttpRequest.Builder request(String path) {
        HttpRequest.Builder b =
                HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(15));
        if (token != null) b.header("Authorization", "Bearer " + token);
        return b;
    }

    private JsonNode decode(HttpResponse<byte[]> response) throws IOException {
        JsonNode body =
                response.body().length == 0 ? JSON.nullNode() : JSON.readTree(response.body());
        if (response.statusCode() < 200 || response.statusCode() >= 300)
            throw new ApiException(
                    body.path("message").asText("Ошибка запроса: HTTP " + response.statusCode()));
        return body;
    }

    public static String q(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    public static class ApiException extends RuntimeException {
        public ApiException(String message) {
            super(message);
        }
    }
}
