package com.trustchain.auth;

public class AuthUser {

    private final Long id;
    private final Long orgId;
    private final String username;
    private final String displayName;
    private final String role;

    public AuthUser(Long id, Long orgId, String username, String displayName, String role) {
        this.id = id;
        this.orgId = orgId;
        this.username = username;
        this.displayName = displayName;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public Long getOrgId() {
        return orgId;
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getRole() {
        return role;
    }

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    public boolean canIssue() {
        return "ADMIN".equals(role) || "ISSUER".equals(role);
    }

    public boolean canRevoke() {
        return canIssue();
    }

    public boolean canVerify() {
        return true;
    }
}
