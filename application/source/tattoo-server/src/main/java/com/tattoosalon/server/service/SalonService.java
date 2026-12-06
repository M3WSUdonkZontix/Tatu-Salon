package com.tattoosalon.server.service;

import com.tattoosalon.server.db.DatabaseManager;
import com.tattoosalon.server.model.Requests;
import com.tattoosalon.server.security.AuthService;
import com.tattoosalon.server.security.SessionUser;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class SalonService {
    private final DatabaseManager db;
    private final TransactionTemplate tx;
    private final AuthService auth;
    private static final String APPOINTMENTS =
            "SELECT a.*,c.full_name AS client_name,m.full_name AS master_name,s.name AS"
                + " service_name,sa.city FROM appointments a JOIN clients c ON c.id=a.client_id"
                + " JOIN masters m ON m.id=a.master_id JOIN services s ON s.id=a.service_id JOIN"
                + " salons sa ON sa.id=m.salon_id ";

    public SalonService(DatabaseManager db, TransactionTemplate tx, AuthService auth) {
        this.db = db;
        this.tx = tx;
        this.auth = auth;
    }

    public void admin(SessionUser u) {
        if (!u.admin()) throw error(403, "Действие доступно администратору");
    }

    public ResponseStatusException error(int code, String message) {
        return new ResponseStatusException(HttpStatus.valueOf(code), message);
    }

    private void exists(String table, long id) {
        if (db.one("SELECT id FROM " + table + " WHERE id=?", id) == null)
            throw error(404, "Запись не найдена");
    }

    public List<Map<String, Object>> masters(String search) {
        return db.list(
                "SELECT m.*,sa.name AS salon_name,sa.city,COALESCE((SELECT ROUND(AVG(r.rating),1)"
                    + " FROM reviews r WHERE r.master_id=m.id),0) AS rating FROM masters m JOIN"
                    + " salons sa ON sa.id=m.salon_id WHERE m.active AND (m.full_name ILIKE ? OR"
                    + " m.specialization ILIKE ?) ORDER BY m.full_name",
                "%" + search + "%",
                "%" + search + "%");
    }

    public List<Map<String, Object>> services(String search, Long categoryId) {
        return db.list(
                "SELECT s.*,c.name AS category_name FROM services s JOIN service_categories c ON"
                    + " c.id=s.category_id WHERE s.active AND s.name ILIKE ? AND (?::bigint IS NULL"
                    + " OR s.category_id=?) ORDER BY c.name,s.name",
                "%" + search + "%",
                categoryId,
                categoryId);
    }

    public List<Map<String, Object>> categories() {
        return db.list("SELECT * FROM service_categories ORDER BY name");
    }

    public List<Map<String, Object>> salons() {
        return db.list("SELECT * FROM salons ORDER BY city");
    }

    public List<Map<String, Object>> appointments(
            SessionUser u, LocalDate from, LocalDate to, String status, Long masterId) {
        String scope =
                u.admin()
                        ? "TRUE"
                        : u.master()
                                ? "a.master_id=" + u.masterId()
                                : "a.client_id=" + u.clientId();
        return db.list(
                APPOINTMENTS
                        + "WHERE NOT a.archived AND "
                        + scope
                        + " AND a.appointment_time>=? AND a.appointment_time<? AND (?='' OR"
                        + " a.status=?) AND (?::bigint IS NULL OR a.master_id=?) ORDER BY"
                        + " a.appointment_time",
                Timestamp.valueOf(from.atStartOfDay()),
                Timestamp.valueOf(to.plusDays(1).atStartOfDay()),
                status,
                status,
                masterId,
                masterId);
    }

    public List<Map<String, Object>> availability(long master, LocalDate date) {
        exists("masters", master);
        return db.list(
                "SELECT appointment_time,end_time,status FROM appointments WHERE master_id=? AND"
                    + " status<>'CANCELED' AND appointment_time>=? AND appointment_time<? ORDER BY"
                    + " appointment_time",
                master,
                Timestamp.valueOf(date.atStartOfDay()),
                Timestamp.valueOf(date.plusDays(1).atStartOfDay()));
    }

    public Map<String, Object> owned(SessionUser u, long id) {
        Map<String, Object> row = db.one(APPOINTMENTS + " WHERE a.id=?", id);
        if (row == null
                || (!u.admin()
                        && !(u.client()
                                && u.clientId() != null
                                && u.clientId().equals(num(row, "clientId")))
                        && !(u.master()
                                && u.masterId() != null
                                && u.masterId().equals(num(row, "masterId")))))
            throw error(404, "Запись не найдена");
        return row;
    }

    private Long num(Map<String, Object> r, String key) {
        return ((Number) r.get(key)).longValue();
    }

    public Map<String, Object> book(SessionUser u, Requests.Appointment input) {
        if (!u.client()) throw error(403, "Запись оформляется из учётной записи клиента");
        Map<String, Object> service =
                db.one(
                        "SELECT duration_minutes FROM services WHERE id=? AND active",
                        input.serviceId());
        if (service == null) throw error(404, "Услуга не найдена");
        ScheduleRules.validate(
                input.appointmentTime(),
                ((Number) service.get("durationMinutes")).intValue(),
                LocalDate.now(ZoneId.of("Europe/Saratov")));
        return tx.execute(
                s -> {
                    long id =
                            db.id(
                                    "SELECT book_appointment(?,?,?,?)",
                                    u.id(),
                                    input.masterId(),
                                    input.serviceId(),
                                    Timestamp.valueOf(input.appointmentTime()));
                    return owned(u, id);
                });
    }

    public Map<String, Object> status(SessionUser u, long id, String status) {
        if (!List.of("CANCELED", "COMPLETED").contains(status))
            throw error(400, "Недопустимый статус");
        return tx.execute(
                s -> {
                    db.one("SELECT id FROM appointments WHERE id=? FOR UPDATE", id);
                    Map<String, Object> row = owned(u, id);
                    if (Boolean.TRUE.equals(row.get("archived")))
                        throw error(409, "Запись находится в архиве");
                    if (!"CONFIRMED".equals(row.get("status")))
                        throw error(409, "Изменить можно только подтверждённую запись");
                    if (u.client() && !"CANCELED".equals(status))
                        throw error(403, "Клиент может только отменить запись");
                    db.one(
                            "SELECT set_config('salon.actor_user_id',?,true)",
                            Long.toString(u.id()));
                    db.update("UPDATE appointments SET status=? WHERE id=?", status, id);
                    return owned(u, id);
                });
    }

    public void archive(SessionUser u, long id) {
        if (!u.master() && !u.admin()) throw error(403, "Доступно мастеру или администратору");
        tx.executeWithoutResult(
                s -> {
                    db.one("SELECT id FROM appointments WHERE id=? FOR UPDATE", id);
                    Map<String, Object> row = owned(u, id);
                    if ("CONFIRMED".equals(row.get("status")))
                        throw error(409, "Активную запись нельзя архивировать");
                    db.update("UPDATE appointments SET archived=TRUE WHERE id=?", id);
                });
    }

    public List<Map<String, Object>> history(SessionUser u, Long id) {
        if (id != null) owned(u, id);
        String scope =
                u.admin()
                        ? "TRUE"
                        : u.master()
                                ? "a.master_id=" + u.masterId()
                                : "a.client_id=" + u.clientId();
        return db.list(
                "SELECT h.*,m.full_name AS master_name,c.full_name AS"
                    + " client_name,COALESCE(u.username,'SQL') AS actor_name FROM"
                    + " appointment_status_history h JOIN appointments a ON a.id=h.appointment_id"
                    + " JOIN masters m ON m.id=a.master_id JOIN clients c ON c.id=a.client_id LEFT"
                    + " JOIN users u ON u.id=h.actor_user_id WHERE "
                        + scope
                        + " AND (?::bigint IS NULL OR a.id=?) ORDER BY h.changed_at DESC,h.id DESC",
                id,
                id);
    }

    public Map<String, Object> saveMaster(SessionUser u, Long id, Requests.Master input) {
        admin(u);
        return tx.execute(
                s -> {
                    if (id == null) {
                        if (input.username() == null
                                || !input.username().matches("[a-zA-Z0-9_]{3,30}")
                                || input.password() == null
                                || input.password().length() < 8)
                            throw error(
                                    400,
                                    "Новому мастеру нужны логин (3–30 символов) и пароль от 8"
                                            + " символов");
                        long userId =
                                db.id(
                                        "INSERT INTO users(username,password_hash,role)"
                                                + " VALUES(?,?,'MASTER') RETURNING id",
                                        input.username().toLowerCase(Locale.ROOT),
                                        auth.encode(input.password()));
                        long masterId =
                                db.id(
                                        "INSERT INTO"
                                            + " masters(user_id,salon_id,full_name,specialization,experience,phone)"
                                            + " VALUES(?,?,?,?,?,?) RETURNING id",
                                        userId,
                                        input.salonId(),
                                        input.fullName().trim(),
                                        input.specialization().trim(),
                                        input.experience(),
                                        blank(input.phone()));
                        return db.one("SELECT * FROM masters WHERE id=?", masterId);
                    }
                    exists("masters", id);
                    db.update(
                            "UPDATE masters SET"
                                + " salon_id=?,full_name=?,specialization=?,experience=?,phone=?"
                                + " WHERE id=?",
                            input.salonId(),
                            input.fullName().trim(),
                            input.specialization().trim(),
                            input.experience(),
                            blank(input.phone()),
                            id);
                    return db.one("SELECT * FROM masters WHERE id=?", id);
                });
    }

    private String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public void deleteMaster(SessionUser u, long id) {
        admin(u);
        tx.executeWithoutResult(
                s -> {
                    Map<String, Object> master =
                            db.one("SELECT user_id FROM masters WHERE id=? FOR UPDATE", id);
                    if (master == null) throw error(404, "Мастер не найден");
                    db.update("DELETE FROM masters WHERE id=?", id);
                    if (master.get("userId") != null) {
                        db.update(
                                "UPDATE users SET enabled=FALSE WHERE id=?", master.get("userId"));
                        db.update(
                                "DELETE FROM login_sessions WHERE user_id=?", master.get("userId"));
                    }
                });
    }

    public Map<String, Object> saveService(SessionUser u, Long id, Requests.Service r) {
        admin(u);
        if (r.durationMinutes() % 30 != 0)
            throw error(400, "Длительность должна быть кратна 30 минутам");
        if (r.basePrice().scale() > 2 || r.basePrice().doubleValue() > 1000000)
            throw error(400, "Цена: до 1 000 000 рублей и двух знаков после запятой");
        if (id == null)
            id =
                    db.id(
                            "INSERT INTO"
                                + " services(category_id,name,base_price,complexity,duration_minutes)"
                                + " VALUES(?,?,?,?,?) RETURNING id",
                            r.categoryId(),
                            r.name().trim(),
                            r.basePrice(),
                            r.complexity(),
                            r.durationMinutes());
        else {
            exists("services", id);
            db.update(
                    "UPDATE services SET"
                        + " category_id=?,name=?,base_price=?,complexity=?,duration_minutes=? WHERE"
                        + " id=?",
                    r.categoryId(),
                    r.name().trim(),
                    r.basePrice(),
                    r.complexity(),
                    r.durationMinutes(),
                    id);
        }
        return db.one("SELECT * FROM services WHERE id=?", id);
    }

    public void deleteService(SessionUser u, long id) {
        admin(u);
        exists("services", id);
        db.update("DELETE FROM services WHERE id=?", id);
    }

    public Map<String, Object> saveCategory(SessionUser u, Long id, Requests.Category r) {
        admin(u);
        if (id == null)
            id =
                    db.id(
                            "INSERT INTO service_categories(name) VALUES(?) RETURNING id",
                            r.name().trim());
        else {
            exists("service_categories", id);
            db.update("UPDATE service_categories SET name=? WHERE id=?", r.name().trim(), id);
        }
        return db.one("SELECT * FROM service_categories WHERE id=?", id);
    }

    public void deleteCategory(SessionUser u, long id) {
        admin(u);
        exists("service_categories", id);
        db.update("DELETE FROM service_categories WHERE id=?", id);
    }

    public Map<String, Object> saveSalon(SessionUser u, long id, Requests.Salon r) {
        admin(u);
        exists("salons", id);
        if (r.latitude().abs().doubleValue() > 85 || r.longitude().abs().doubleValue() > 180)
            throw error(400, "Координаты вне допустимого диапазона");
        db.update(
                "UPDATE salons SET name=?,city=?,address=?,latitude=?,longitude=?,demo=? WHERE"
                        + " id=?",
                r.name().trim(),
                r.city().trim(),
                r.address().trim(),
                r.latitude(),
                r.longitude(),
                r.demo(),
                id);
        return db.one("SELECT * FROM salons WHERE id=?", id);
    }

    public List<Map<String, Object>> reviews(Long masterId) {
        return db.list(
                "SELECT r.id,r.master_id,r.rating,r.comment,r.created_at,c.full_name AS"
                        + " client_name,m.full_name AS master_name FROM reviews r JOIN clients c ON"
                        + " c.id=r.client_id JOIN masters m ON m.id=r.master_id WHERE (?::bigint IS"
                        + " NULL OR r.master_id=?) ORDER BY r.created_at DESC",
                masterId,
                masterId);
    }

    public Map<String, Object> addReview(SessionUser u, Requests.Review r) {
        if (!u.client()) throw error(403, "Отзыв оставляет клиент");
        if (db.one(
                        "SELECT id FROM appointments WHERE client_id=? AND master_id=? AND"
                                + " status='COMPLETED' LIMIT 1",
                        u.clientId(),
                        r.masterId())
                == null) throw error(409, "Отзыв доступен после завершённого посещения");
        long id =
                db.id(
                        "INSERT INTO reviews(client_id,master_id,rating,comment) VALUES(?,?,?,?)"
                                + " RETURNING id",
                        u.clientId(),
                        r.masterId(),
                        r.rating(),
                        r.comment().trim());
        return Map.of("id", id);
    }

    public List<Map<String, Object>> waitlist(SessionUser u) {
        String scope =
                u.admin()
                        ? "TRUE"
                        : u.master()
                                ? "w.master_id=" + u.masterId()
                                : "w.client_id=" + u.clientId();
        return db.list(
                "SELECT w.*,c.full_name AS client_name,m.full_name AS master_name,s.name AS"
                        + " service_name FROM waitlist_entries w JOIN clients c ON c.id=w.client_id"
                        + " JOIN masters m ON m.id=w.master_id JOIN services s ON s.id=w.service_id"
                        + " WHERE "
                        + scope
                        + " ORDER BY w.preferred_date,w.created_at");
    }

    private Map<String, Object> ownedWait(SessionUser u, long id, boolean locked) {
        Map<String, Object> w =
                db.one(
                        "SELECT * FROM waitlist_entries WHERE id=?" + (locked ? " FOR UPDATE" : ""),
                        id);
        if (w == null
                || (!u.admin()
                        && !(u.client() && u.clientId().equals(num(w, "clientId")))
                        && !(u.master() && u.masterId().equals(num(w, "masterId")))))
            throw error(404, "Заявка не найдена");
        return w;
    }

    public Map<String, Object> addWait(SessionUser u, Requests.Waitlist r) {
        if (!u.client()) throw error(403, "Заявку создаёт клиент");
        if (!r.preferredDate().isAfter(LocalDate.now(ZoneId.of("Europe/Saratov"))))
            throw error(400, "Укажите будущую дату");
        long id =
                db.id(
                        "INSERT INTO"
                                + " waitlist_entries(client_id,master_id,service_id,preferred_date)"
                                + " VALUES(?,?,?,?) RETURNING id",
                        u.clientId(),
                        r.masterId(),
                        r.serviceId(),
                        java.sql.Date.valueOf(r.preferredDate()));
        return ownedWait(u, id, false);
    }

    public Map<String, Object> offer(SessionUser u, long id, Requests.Offer r) {
        if (u.client()) throw error(403, "Время предлагает мастер или администратор");
        return tx.execute(
                s -> {
                    Map<String, Object> w = ownedWait(u, id, true);
                    if (!"WAITING".equals(w.get("status")))
                        throw error(409, "Заявка уже обработана");
                    if (!r.appointmentTime()
                            .toLocalDate()
                            .toString()
                            .equals(w.get("preferredDate")))
                        throw error(400, "Предложение должно быть на желаемую дату");
                    Map<String, Object> service =
                            db.one(
                                    "SELECT duration_minutes FROM services WHERE id=?",
                                    w.get("serviceId"));
                    ScheduleRules.validate(
                            r.appointmentTime(),
                            ((Number) service.get("durationMinutes")).intValue(),
                            LocalDate.now(ZoneId.of("Europe/Saratov")));
                    db.update(
                            "UPDATE waitlist_entries SET status='OFFERED',offered_time=? WHERE"
                                    + " id=?",
                            Timestamp.valueOf(r.appointmentTime()),
                            id);
                    return ownedWait(u, id, false);
                });
    }

    public Map<String, Object> accept(SessionUser u, long id) {
        if (!u.client()) throw error(403, "Предложение принимает клиент");
        return tx.execute(
                s -> {
                    Map<String, Object> w = ownedWait(u, id, true);
                    if (!"OFFERED".equals(w.get("status")))
                        throw error(409, "Нет активного предложения");
                    Map<String, Object> a =
                            book(
                                    u,
                                    new Requests.Appointment(
                                            num(w, "masterId"),
                                            num(w, "serviceId"),
                                            LocalDateTime.parse((String) w.get("offeredTime"))));
                    db.update(
                            "UPDATE waitlist_entries SET status='BOOKED',appointment_id=? WHERE"
                                    + " id=?",
                            a.get("id"),
                            id);
                    return a;
                });
    }

    public void cancelWait(SessionUser u, long id) {
        tx.executeWithoutResult(
                s -> {
                    Map<String, Object> w = ownedWait(u, id, true);
                    if (!List.of("WAITING", "OFFERED").contains(w.get("status")))
                        throw error(409, "Заявка уже закрыта");
                    db.update("UPDATE waitlist_entries SET status='CANCELED' WHERE id=?", id);
                });
    }
}
