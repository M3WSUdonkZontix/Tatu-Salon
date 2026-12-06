package com.tattoosalon.client;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.tattoosalon.client.api.ApiClient;

import org.junit.jupiter.api.Test;

class ApiClientTest {
    @Test
    void rejectsPlainHttpForRemoteCredentials() {
        assertThrows(IllegalArgumentException.class, () -> new ApiClient("http://example.org"));
    }

    @Test
    void permitsLoopbackForLocalInstallation() {
        assertDoesNotThrow(() -> new ApiClient("http://127.0.0.1:18083"));
    }

    @Test
    void permitsHttpsForNetworkInstallation() {
        assertDoesNotThrow(() -> new ApiClient("https://example.org"));
    }

    @Test
    void queryTextCannotCreateAdditionalParameters() {
        assertEquals("name%26role%3DADMIN", ApiClient.q("name&role=ADMIN"));
    }
}
