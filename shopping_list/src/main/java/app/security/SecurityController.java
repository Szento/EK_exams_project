package app.security;

import java.text.ParseException;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import app.dto.LoginDTO;
import app.dto.RegisterDTO;
import app.dto.UserDTO;
import app.entities.Authenticator;
import app.exceptions.APIException;
import app.utils.Utils;
import ch.qos.logback.core.util.COWArrayList;
import dk.bugelhartmann.ITokenSecurity;
import dk.bugelhartmann.TokenCreationException;
import dk.bugelhartmann.TokenSecurity;
import dk.bugelhartmann.TokenVerificationException;
import io.javalin.http.Context;
import io.javalin.http.HandlerType;

public class SecurityController {
    private final ISecurityDAO securityDAO;
    private final ITokenSecurity tokenSecurity = new TokenSecurity();

    public SecurityController(ISecurityDAO securityDAO){
        this.securityDAO = securityDAO;
    }

    //POST /auth/login body: {"email": "...", "password": "..." }
    public void login(Context ctx){
        LoginDTO dto = ctx.bodyAsClass(LoginDTO.class);
        if(isBlank(dto.email()) || isBlank(dto.password())){
            throw new APIException(400, "Email and password are required");
        }
        Authenticator auth = securityDAO.getVerifiedUser(dto.email(), dto.password());
        ctx.status(200).json(createResponse(auth));
    }

    //POST /auth/register   body: { "username", "password", "firstName", "lastName", "email", "phoneNumber", "city" }
    public void register(Context ctx){
        RegisterDTO dto = ctx.bodyAsClass(RegisterDTO.class);
        if(isBlank(dto.username()) || isBlank(dto.password()) || isBlank(dto.email())){
            throw new APIException(400, "Username, password and email are required");
        }
        if(!dto.email().contains("@")){
            throw new APIException(400, "Email is not valid");
        }
        Authenticator auth = securityDAO.createUser(dto);
        ctx.status(201).json(createResponse(auth));
    }

    // GET /auth/me  (needs token). React uses it to get the logged in users info
    public void me(Context ctx){
        dk.bugelhartmann.UserDTO tokenUser = ctx.attribute("user");
        Authenticator auth = securityDAO.getByUsername(tokenUser.getUsername());
        ctx.json(UserDTO.fromEntity(auth.getUser()));
    }

    //Runs BEFORE every route. checks that the request has a valid token(if the route needs one)
    public void authenticate(Context ctx){
        if(ctx.method() == HandlerType.OPTIONS) return;
        if(isOpenEndpoint(ctx)) return;

        String header = ctx.header("Authorization");
        if(header == null || !header.startsWith("Bearer ")){
            throw new APIException(401, "Missing token. Send header: Authorization: Bearer <token>");
        }
        String token = header.substring(7); //removes "Bearer "
        dk.bugelhartmann.UserDTO tokenUser = verifyToken(token);
        ctx.attribute("user", tokenUser); //saved so autherize and controllers can use it
    }

    //Runs AFTER authenticate. checks that the user has one of the routes roles
    public void authorize(Context ctx){
        if(ctx.method() == HandlerType.OPTIONS) return;
        if(isOpenEndpoint(ctx)) return;

        dk.bugelhartmann.UserDTO tokenUser = ctx.attribute("user");
        if(tokenUser == null){
            throw new APIException(401, "Not logged in");
        }
        Set<String> allowed = allowedRoles(ctx);
        boolean hasRole = tokenUser.getRoles().stream().anyMatch(role -> allowed.contains(role.toUpperCase()));
        if(!hasRole){
            throw new APIException(403, "You do not have access to this resourse");
        }
    }

    //The roles written on the route in Routes.java(USER, ADMIN)
    private Set<String> allowedRoles(Context ctx){
        return ctx.routeRoles().stream()
                .map(role -> role.toString().toUpperCase())
                .collect(Collectors.toSet());
    }

    // A route with no roles or with ANYONE, is open to everyone
    private boolean isOpenEndpoint(Context ctx){
        Set<String> allowed = allowedRoles(ctx);
        return allowed.isEmpty() || allowed.contains("ANYONE");
    }

    private dk.bugelhartmann.UserDTO verifyToken(String token){
        try{
            if(!tokenSecurity.tokenIsValid(token, getConfig("SECRET_KEY"))){
                throw new APIException(401, "Invalid token");
            }
            if(!tokenSecurity.tokenNotExpired(token)){
                throw new APIException(401, "Token has expired, please log in again");
            }
            return tokenSecurity.getUserWithRolesFromToken(token);
        } catch (ParseException | TokenVerificationException e){
            throw new APIException(401, "Invalid token");
        }
    }

    //WHAT REACT gets back, token + userinfo(without password)
    private Map<String, Object> createResponse(Authenticator auth){
        return Map.of(
            "token", createToken(auth),
            "user", UserDTO.fromEntity(auth.getUser())
        );
    }

    private String createToken(Authenticator auth){
        dk.bugelhartmann.UserDTO tokenUser = new dk.bugelhartmann.UserDTO(auth.getUsername(), auth.getRolesAsString());
        try{
            return tokenSecurity.createToken(tokenUser, getConfig("ISSUER"), getConfig("TOKEN_EXPIRE_TIME"), getConfig("SECRET_KEY"));
        } catch (TokenCreationException e){
            throw new APIException(500, "Could not create token");
        }
    }

    private String getConfig(String key){
        return System.getenv("DEPLOYED") != null
            ? System.getenv(key)
            : Utils.getPropertyValue(key, "config.properties");
    }

    private boolean isBlank(String s){
        return s == null || s.isBlank();
    }
}
