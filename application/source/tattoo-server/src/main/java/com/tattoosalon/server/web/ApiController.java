package com.tattoosalon.server.web;

import com.tattoosalon.server.model.Requests;
import com.tattoosalon.server.security.AuthService;
import com.tattoosalon.server.security.SessionUser;
import com.tattoosalon.server.service.SalonService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final SalonService service;
    private final AuthService auth;

    public ApiController(SalonService service, AuthService auth) {
        this.service = service;
        this.auth = auth;
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> register(@Valid @RequestBody Requests.Register r) {
        return auth.register(r);
    }

    @PostMapping("/auth/login")
    public Map<String, Object> login(@Valid @RequestBody Requests.Login r) {
        return auth.login(r);
    }

    @PostMapping("/auth/logout")
    public Map<String, Object> logout(@RequestHeader("Authorization") String header) {
        auth.logout(header.substring(7));
        return Map.of("message", "Выход выполнен");
    }

    @GetMapping("/me")
    public Map<String, Object> me(@RequestAttribute("user") SessionUser u) {
        return auth.view(u.id());
    }

    @GetMapping("/masters")
    public List<Map<String, Object>> masters(@RequestParam(defaultValue = "") String search) {
        return service.masters(search);
    }

    @GetMapping("/services")
    public List<Map<String, Object>> services(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Long categoryId) {
        return service.services(search, categoryId);
    }

    @GetMapping("/categories")
    public List<Map<String, Object>> categories() {
        return service.categories();
    }

    @GetMapping({"/salons", "/public/salons"})
    public List<Map<String, Object>> salons() {
        return service.salons();
    }

    @GetMapping("/appointments")
    public List<Map<String, Object>> appointments(
            @RequestAttribute("user") SessionUser u,
            @RequestParam LocalDate from,
            @RequestParam LocalDate to,
            @RequestParam(defaultValue = "") String status,
            @RequestParam(required = false) Long masterId) {
        if (to.isBefore(from) || from.plusYears(3).isBefore(to))
            throw service.error(400, "Некорректный диапазон дат");
        return service.appointments(u, from, to, status, masterId);
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> book(
            @RequestAttribute("user") SessionUser u, @Valid @RequestBody Requests.Appointment r) {
        return service.book(u, r);
    }

    @PutMapping("/appointments/{id}/status")
    public Map<String, Object> status(
            @RequestAttribute("user") SessionUser u,
            @PathVariable long id,
            @Valid @RequestBody Requests.Status r) {
        return service.status(u, id, r.status());
    }

    @DeleteMapping("/appointments/{id}")
    public void archive(@RequestAttribute("user") SessionUser u, @PathVariable long id) {
        service.archive(u, id);
    }

    @GetMapping("/history")
    public List<Map<String, Object>> history(
            @RequestAttribute("user") SessionUser u,
            @RequestParam(required = false) Long appointmentId) {
        return service.history(u, appointmentId);
    }

    @GetMapping("/masters/{id}/calendar")
    public List<Map<String, Object>> calendar(@PathVariable long id, @RequestParam LocalDate date) {
        return service.availability(id, date);
    }

    @GetMapping("/reviews")
    public List<Map<String, Object>> reviews(@RequestParam(required = false) Long masterId) {
        return service.reviews(masterId);
    }

    @PostMapping("/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> review(
            @RequestAttribute("user") SessionUser u, @Valid @RequestBody Requests.Review r) {
        return service.addReview(u, r);
    }

    @GetMapping("/waitlist")
    public List<Map<String, Object>> waitlist(@RequestAttribute("user") SessionUser u) {
        return service.waitlist(u);
    }

    @PostMapping("/waitlist")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> waitAdd(
            @RequestAttribute("user") SessionUser u, @Valid @RequestBody Requests.Waitlist r) {
        return service.addWait(u, r);
    }

    @PostMapping("/waitlist/{id}/offer")
    public Map<String, Object> offer(
            @RequestAttribute("user") SessionUser u,
            @PathVariable long id,
            @Valid @RequestBody Requests.Offer r) {
        return service.offer(u, id, r);
    }

    @PostMapping("/waitlist/{id}/accept")
    public Map<String, Object> accept(
            @RequestAttribute("user") SessionUser u, @PathVariable long id) {
        return service.accept(u, id);
    }

    @DeleteMapping("/waitlist/{id}")
    public void waitCancel(@RequestAttribute("user") SessionUser u, @PathVariable long id) {
        service.cancelWait(u, id);
    }

    @PostMapping("/admin/masters")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> masterAdd(
            @RequestAttribute("user") SessionUser u, @Valid @RequestBody Requests.Master r) {
        return service.saveMaster(u, null, r);
    }

    @PutMapping("/admin/masters/{id}")
    public Map<String, Object> masterEdit(
            @RequestAttribute("user") SessionUser u,
            @PathVariable long id,
            @Valid @RequestBody Requests.Master r) {
        return service.saveMaster(u, id, r);
    }

    @DeleteMapping("/admin/masters/{id}")
    public void masterDelete(@RequestAttribute("user") SessionUser u, @PathVariable long id) {
        service.deleteMaster(u, id);
    }

    @PostMapping("/admin/services")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> serviceAdd(
            @RequestAttribute("user") SessionUser u, @Valid @RequestBody Requests.Service r) {
        return service.saveService(u, null, r);
    }

    @PutMapping("/admin/services/{id}")
    public Map<String, Object> serviceEdit(
            @RequestAttribute("user") SessionUser u,
            @PathVariable long id,
            @Valid @RequestBody Requests.Service r) {
        return service.saveService(u, id, r);
    }

    @DeleteMapping("/admin/services/{id}")
    public void serviceDelete(@RequestAttribute("user") SessionUser u, @PathVariable long id) {
        service.deleteService(u, id);
    }

    @PostMapping("/admin/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> categoryAdd(
            @RequestAttribute("user") SessionUser u, @Valid @RequestBody Requests.Category r) {
        return service.saveCategory(u, null, r);
    }

    @PutMapping("/admin/categories/{id}")
    public Map<String, Object> categoryEdit(
            @RequestAttribute("user") SessionUser u,
            @PathVariable long id,
            @Valid @RequestBody Requests.Category r) {
        return service.saveCategory(u, id, r);
    }

    @DeleteMapping("/admin/categories/{id}")
    public void categoryDelete(@RequestAttribute("user") SessionUser u, @PathVariable long id) {
        service.deleteCategory(u, id);
    }

    @PutMapping("/admin/salons/{id}")
    public Map<String, Object> salonEdit(
            @RequestAttribute("user") SessionUser u,
            @PathVariable long id,
            @Valid @RequestBody Requests.Salon r) {
        return service.saveSalon(u, id, r);
    }
}
