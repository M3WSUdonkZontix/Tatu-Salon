package com.tattoosalon;
import com.tattoosalon.models.Appointment;
import com.tattoosalon.models.User;
import com.tattoosalon.utils.Session;
import java.time.LocalDateTime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecoveredModelsTest {
    @AfterEach void clearSession() { Session.logout(); }
    @Test void formatsDateForRussianTable() {
        Appointment appointment = new Appointment();
        appointment.setAppointmentTime(LocalDateTime.of(2026, 12, 12, 10, 30));
        assertEquals("12.12.2026 10:30", appointment.getFormattedTime());
    }
    @Test void emptyDateDoesNotBreakTableRendering() {
        assertEquals("", new Appointment().getFormattedTime());
    }
    @Test void translatesKnownStatusesAndPreservesUnknownValues() {
        Appointment appointment = new Appointment();
        assertEquals("", appointment.getLocalizedStatus());
        appointment.setStatus("CONFIRMED"); assertEquals("Подтверждена", appointment.getLocalizedStatus());
        appointment.setStatus("CANCELED"); assertEquals("Отменена", appointment.getLocalizedStatus());
        appointment.setStatus("COMPLETED"); assertEquals("Выполнена", appointment.getLocalizedStatus());
        appointment.setStatus("OTHER"); assertEquals("OTHER", appointment.getLocalizedStatus());
    }
    @Test void joinedNamesFallBackToForeignKeyIdentifiers() {
        Appointment appointment = new Appointment();
        appointment.setMasterId(3); appointment.setServiceId(5); appointment.setClientId(9);
        assertEquals("3", appointment.getMasterName());
        assertEquals("5", appointment.getServiceName());
        assertEquals("9", appointment.getClientName());
        appointment.setMasterName("Тестовый мастер");
        assertEquals("Тестовый мастер", appointment.getMasterName());
    }
    @Test void logoutClearsTheCurrentIdentity() {
        assertFalse(Session.isLoggedIn());
        User user = new User(1, "test", "CLIENT", 7, null);
        Session.setCurrentUser(user);
        assertSame(user, Session.getCurrentUser());
        assertTrue(Session.isLoggedIn());
        Session.logout();
        assertNull(Session.getCurrentUser());
        assertFalse(Session.isLoggedIn());
    }
}
