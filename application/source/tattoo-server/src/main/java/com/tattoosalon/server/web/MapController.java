package com.tattoosalon.server.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/** Small on-demand map cache. No bulk download, prefetch or user geolocation. */
@RestController
public class MapController {
    private final Path cache;
    private final String tileTemplate;
    private final HttpClient http =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ConcurrentHashMap<String, Object> locks = new ConcurrentHashMap<>();

    public MapController(@Value("${salon.data-dir}") String dataDir) {
        cache = Path.of(dataDir).resolve("map-cache");
        tileTemplate =
                System.getenv()
                        .getOrDefault(
                                "SALON_TILE_URL", "https://tile.openstreetmap.org/{z}/{x}/{y}.png");
    }

    @GetMapping(value = "/api/map/tiles/{z}/{x}/{y}.png", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> tile(
            @PathVariable int z, @PathVariable int x, @PathVariable int y)
            throws InterruptedException {
        if (z < 0 || z > 19 || x < 0 || y < 0 || x >= (1 << z) || y >= (1 << z))
            return ResponseEntity.badRequest().build();
        String key = z + "-" + x + "-" + y;
        Object lock = locks.computeIfAbsent(key, k -> new Object());
        try {
            synchronized (lock) {
                Path file = cache.resolve(key + ".png");
                boolean present = Files.isRegularFile(file);
                if (present
                        && System.currentTimeMillis() - Files.getLastModifiedTime(file).toMillis()
                                < Duration.ofDays(7).toMillis())
                    return png(Files.readAllBytes(file));
                String url =
                        tileTemplate
                                .replace("{z}", "" + z)
                                .replace("{x}", "" + x)
                                .replace("{y}", "" + y);
                HttpRequest req =
                        HttpRequest.newBuilder(URI.create(url))
                                .timeout(Duration.ofSeconds(8))
                                .header(
                                        "User-Agent",
                                        "TattooSalonPractice/1.0 (educational desktop salon map)")
                                .header("Referer", "http://localhost:18083/map/index.html")
                                .GET()
                                .build();
                try {
                    HttpResponse<byte[]> response =
                            http.send(req, HttpResponse.BodyHandlers.ofByteArray());
                    byte[] bytes = response.body();
                    if (response.statusCode() != 200
                            || bytes.length < 8
                            || bytes[0] != (byte) 137
                            || bytes[1] != 80
                            || bytes.length > 2097152) {
                        return present
                                ? png(Files.readAllBytes(file))
                                : ResponseEntity.status(503).build();
                    }
                    Files.createDirectories(cache);
                    Path temp = Files.createTempFile(cache, key, ".tmp");
                    Files.write(temp, bytes);
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
                    return png(bytes);
                } catch (IOException ex) {
                    return present
                            ? png(Files.readAllBytes(file))
                            : ResponseEntity.status(503).build();
                }
            }
        } catch (IOException ex) {
            return ResponseEntity.status(503).build();
        } finally {
            locks.remove(key, lock);
        }
    }

    private ResponseEntity<byte[]> png(byte[] bytes) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)))
                .contentType(MediaType.IMAGE_PNG)
                .body(bytes);
    }
}
