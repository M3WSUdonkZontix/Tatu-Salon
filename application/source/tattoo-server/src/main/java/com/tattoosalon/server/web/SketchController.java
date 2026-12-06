package com.tattoosalon.server.web;

import com.tattoosalon.server.db.DatabaseManager;
import com.tattoosalon.server.security.SessionUser;
import com.tattoosalon.server.service.SalonService;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

@RestController
public class SketchController {
    private final DatabaseManager db;
    private final SalonService salon;

    public SketchController(DatabaseManager db, SalonService salon) {
        this.db = db;
        this.salon = salon;
    }

    @GetMapping("/api/sketches")
    public List<Map<String, Object>> list(@RequestParam(required = false) Long masterId) {
        return db.list(
                "SELECT sk.id,sk.master_id,sk.title,sk.created_date,m.full_name AS master_name FROM"
                    + " sketches sk JOIN masters m ON m.id=sk.master_id WHERE (?::bigint IS NULL OR"
                    + " sk.master_id=?) ORDER BY sk.created_date DESC,sk.id DESC",
                masterId,
                masterId);
    }

    @GetMapping(value = "/api/sketches/{id}/image", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] image(@PathVariable long id) {
        if (db.one("SELECT id FROM sketches WHERE id=?", id) == null)
            throw salon.error(404, "Изображение не найдено");
        return db.bytes("SELECT image_data FROM sketches WHERE id=?", id);
    }

    @PostMapping(
            value = "/api/sketches",
            consumes = {MediaType.IMAGE_PNG_VALUE, MediaType.IMAGE_JPEG_VALUE})
    public Map<String, Object> upload(
            @RequestAttribute("user") SessionUser user,
            @RequestParam String title,
            @RequestBody byte[] input)
            throws java.io.IOException {
        if (!user.master()) throw salon.error(403, "Эскизы добавляет мастер");
        if (title.isBlank() || title.length() > 100 || input.length == 0 || input.length > 5242880)
            throw salon.error(400, "Нужно название до 100 символов и PNG/JPEG до 5 МБ");
        try (ImageInputStream stream =
                ImageIO.createImageInputStream(new ByteArrayInputStream(input))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw salon.error(400, "Файл не является PNG/JPEG");
            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName();
                if (!format.equalsIgnoreCase("PNG") && !format.equalsIgnoreCase("JPEG"))
                    throw salon.error(400, "Поддерживаются PNG и JPEG");
                reader.setInput(stream);
                long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
                if (pixels > 12000000)
                    throw salon.error(400, "Изображение слишком большое: максимум 12 Мп");
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                ImageIO.write(reader.read(0), "PNG", output);
                if (output.size() > 5242880)
                    throw salon.error(400, "Изображение после обработки превышает 5 МБ");
                long id =
                        db.id(
                                "INSERT INTO sketches(master_id,title,image_data) VALUES(?,?,?)"
                                        + " RETURNING id",
                                user.masterId(),
                                title.trim(),
                                output.toByteArray());
                return Map.of("id", id);
            } finally {
                reader.dispose();
            }
        } catch (javax.imageio.IIOException ex) {
            throw salon.error(400, "Изображение повреждено или не поддерживается");
        }
    }

    @DeleteMapping("/api/sketches/{id}")
    public void delete(@RequestAttribute("user") SessionUser user, @PathVariable long id) {
        Map<String, Object> row = db.one("SELECT master_id FROM sketches WHERE id=?", id);
        if (row == null
                || (!user.admin()
                        && (!user.master()
                                || !user.masterId()
                                        .equals(((Number) row.get("masterId")).longValue()))))
            throw salon.error(404, "Эскиз не найден");
        db.update("DELETE FROM sketches WHERE id=?", id);
    }
}
