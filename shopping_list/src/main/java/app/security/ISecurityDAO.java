package app.security;

import app.dto.RegisterDTO;
import app.entities.Authenticator;
import app.entities.Role;

public interface ISecurityDAO {
    Authenticator getVerifiedUser(String email, String password);   // login
    Authenticator createUser(RegisterDTO dto);                     // register
    Role createRole(String roleName);
    Authenticator addUserRole(String username, String roleName);   // fx gør en bruger til ADMIN
    Authenticator getByUsername(String username);  // used by /auth/me

}