package com.tattoosalon.models;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Модель записи на приём.
 * Помимо FK-полей содержит строковые поля masterName, serviceName, clientName —
 * они заполняются через JOIN в DatabaseManager и используются в TableView.
 */
public class Appointment {
    private int id;
    private int clientId;
    private int masterId;
    private int serviceId;
    private LocalDateTime appointmentTime;
    private String status;
    private double finalPrice;

    // Поля для отображения (из JOIN, не хранятся в таблице Appointment)
    private String masterName;
    private String serviceName;
    private String clientName;

    private static final DateTimeFormatter DISPLAY_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public Appointment() {}

    // ── геттеры/сеттеры базовых полей ──

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getClientId() { return clientId; }
    public void setClientId(int clientId) { this.clientId = clientId; }

    public int getMasterId() { return masterId; }
    public void setMasterId(int masterId) { this.masterId = masterId; }

    public int getServiceId() { return serviceId; }
    public void setServiceId(int serviceId) { this.serviceId = serviceId; }

    public LocalDateTime getAppointmentTime() { return appointmentTime; }
    public void setAppointmentTime(LocalDateTime appointmentTime) { this.appointmentTime = appointmentTime; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public double getFinalPrice() { return finalPrice; }
    public void setFinalPrice(double finalPrice) { this.finalPrice = finalPrice; }

    // ── геттеры/сеттеры отображаемых полей (из JOIN) ──

    public String getMasterName() { return masterName != null ? masterName : String.valueOf(masterId); }
    public void setMasterName(String masterName) { this.masterName = masterName; }

    public String getServiceName() { return serviceName != null ? serviceName : String.valueOf(serviceId); }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }

    public String getClientName() { return clientName != null ? clientName : String.valueOf(clientId); }
    public void setClientName(String clientName) { this.clientName = clientName; }

    /**
     * Форматированная дата/время для отображения в TableView.
     */
    public String getFormattedTime() {
        return appointmentTime != null ? appointmentTime.format(DISPLAY_FORMATTER) : "";
    }

    /**
     * Локализованный статус для отображения.
     */
    public String getLocalizedStatus() {
        if (status == null) return "";
        return switch (status) {
            case "CONFIRMED" -> "Подтверждена";
            case "CANCELED"  -> "Отменена";
            case "COMPLETED" -> "Выполнена";
            default          -> status;
        };
    }
}