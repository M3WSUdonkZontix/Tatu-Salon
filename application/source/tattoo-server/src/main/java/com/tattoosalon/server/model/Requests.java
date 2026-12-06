package com.tattoosalon.server.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class Requests {
    private Requests() {}

    public record Login(
            @NotBlank @Size(max = 30) String username,
            @NotBlank @Size(max = 128) String password) {}

    public record Register(
            @NotBlank @Size(min = 3, max = 30) @Pattern(regexp = "[a-zA-Z0-9_]+") String username,
            @NotBlank @Size(min = 8, max = 128) String password,
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Pattern(regexp = "[+0-9 ()-]{6,20}") String phone,
            @Email @Size(max = 100) String email) {}

    public record Appointment(
            @NotNull Long masterId,
            @NotNull Long serviceId,
            @NotNull LocalDateTime appointmentTime) {}

    public record Status(@NotBlank String status) {}

    public record Category(@NotBlank @Size(max = 80) String name) {}

    public record Service(
            @NotNull Long categoryId,
            @NotBlank @Size(max = 100) String name,
            @NotNull @DecimalMin("0.01") BigDecimal basePrice,
            @Min(1) @Max(5) int complexity,
            @Min(30) @Max(480) int durationMinutes) {}

    public record Master(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Size(max = 120) String specialization,
            @Min(0) @Max(60) int experience,
            @Size(max = 20) String phone,
            @NotNull Long salonId,
            @Size(max = 30) String username,
            @Size(max = 128) String password) {}

    public record Review(
            @NotNull Long masterId,
            @Min(1) @Max(5) int rating,
            @NotBlank @Size(max = 1500) String comment) {}

    public record Waitlist(
            @NotNull Long masterId, @NotNull Long serviceId, @NotNull LocalDate preferredDate) {}

    public record Offer(@NotNull LocalDateTime appointmentTime) {}

    public record Salon(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 60) String city,
            @NotBlank @Size(max = 200) String address,
            @NotNull BigDecimal latitude,
            @NotNull BigDecimal longitude,
            boolean demo) {}
}
