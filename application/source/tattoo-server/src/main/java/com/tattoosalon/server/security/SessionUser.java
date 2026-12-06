package com.tattoosalon.server.security;

public record SessionUser(long id, String username, String role, Long clientId, Long masterId) {
    public boolean admin() {
        return "ADMIN".equals(role);
    }

    public boolean master() {
        return "MASTER".equals(role);
    }

    public boolean client() {
        return "CLIENT".equals(role);
    }
}
