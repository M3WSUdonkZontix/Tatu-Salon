package com.tattoosalon.models;

/** Reconstructed from the constructor call in the report, not a verbatim listing. */
public class User {
    private final int id;
    private final String login;
    private final String role;
    private final Integer clientId;
    private final Integer masterId;

    public User(int id, String login, String role, Integer clientId, Integer masterId) {
        this.id = id;
        this.login = login;
        this.role = role;
        this.clientId = clientId;
        this.masterId = masterId;
    }
    public int getId() { return id; }
    public String getLogin() { return login; }
    public String getRole() { return role; }
    public Integer getClientId() { return clientId; }
    public Integer getMasterId() { return masterId; }
}
