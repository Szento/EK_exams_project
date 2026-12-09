package app.security;

import java.util.Set;

import app.entities.Role;

public interface ISecurityUser {
    Set<String> getRolesAsString();
    boolean verifyPassword(String pw);
    void addRole(Role role);
    void removeRole(String role);
}
