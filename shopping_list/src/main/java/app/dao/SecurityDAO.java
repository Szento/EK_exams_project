package app.dao;

import app.config.HibernateConfig;
import app.dto.RegisterDTO;
import app.entities.Authenticator;
import app.entities.Role;
import app.entities.User;
import app.exceptions.APIException;
import app.security.ISecurityDAO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

public class SecurityDAO implements ISecurityDAO {
    private final EntityManagerFactory emf = HibernateConfig.getEntityManagerFactory();

    // LOGIN. finds user by email and check password with BCrypt
    @Override
    public Authenticator getVerifiedUser(String email, String password) {
        try (EntityManager em = emf.createEntityManager()) {
            Authenticator auth = em.createQuery(
                    "SELECT a FROM Authenticator a WHERE a.user.email = :email",
                    Authenticator.class).setParameter("email", email)
                    .getResultStream()
                    .findFirst()
                    .orElseThrow(() -> new APIException(401, "Invalid email or password"));

            if (!auth.verifyPassword(password)) {
                throw new APIException(401, "Invalid email or password");
            }
            return auth;
        }
    }

    // REGISTER. checks if username and email is taken, saves User + Authenticator
    // with ROLE USER
    @Override
    public Authenticator createUser(RegisterDTO dto) {
        try (EntityManager em = emf.createEntityManager()) {
            em.getTransaction().begin();
            try {
                boolean usernameTaken = !em
                        .createQuery("SELECT a FROM Authenticator a WHERE a.username = :username", Authenticator.class)
                        .setParameter("username", dto.username())
                        .getResultList().isEmpty();
                if (usernameTaken) {
                    throw new APIException(409, "Username is already taken");
                }

                boolean emailTaken = !em.createQuery("SELECT u FROM User u WHERE u.email = :email", User.class)
                        .setParameter("email", dto.email())
                        .getResultList().isEmpty();
                if (emailTaken) {
                    throw new APIException(409, "Email is already in use");
                }

                Role userRole = em.find(Role.class, "USER");
                if (userRole == null) {
                    userRole = new Role("USER");
                    em.persist(userRole);
                }

                User user = User.builder()
                        .firstName(dto.firstName())
                        .lastName(dto.lastName())
                        .email(dto.email())
                        .phoneNumber(dto.phoneNumber())
                        .city(dto.city())
                        .build();

                Authenticator auth = new Authenticator(dto.username(), dto.password(), user);
                auth.addRole(userRole);
                user.setAuthenticator(auth);

                em.persist(user);
                em.getTransaction().commit();
                return auth;

            } catch (RuntimeException e) {
                if (em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }
                throw e;
            }
        }
    }

    // CREATES ROLE if there arent any
    @Override
    public Role createRole(String roleName) {
        try (EntityManager em = emf.createEntityManager()) {
            Role role = em.find(Role.class, roleName);
            if (role != null) {
                return role;
            }
            em.getTransaction().begin();
            role = new Role(roleName);
            em.persist(role);
            em.getTransaction().commit();
            return role;
        }
    }

    // GIVES a ruser an extre ROLE fx ADMIN
    @Override
    public Authenticator addUserRole(String username, String roleName) {
        try (EntityManager em = emf.createEntityManager()) {
            em.getTransaction().begin();
            Authenticator auth = em
                    .createQuery("SELECT a FROM Authenticator a WHERE a.username = :username", Authenticator.class)
                    .setParameter("username", username)
                    .getResultStream()
                    .findFirst()
                    .orElseThrow(() -> new APIException(404, "User" + username + "not found"));
            
            Role role = em.find(Role.class, roleName);
            if(role == null){
                throw new APIException(404, "Role" + roleName + "not found");
            }

            auth.addRole(role);
            em.getTransaction().commit();
            return auth;
        }
    }

    //FINDS a user by username (used by /auth/me)
    @Override
    public Authenticator getByUsername(String username){
        try(EntityManager em = emf.createEntityManager()){
            return em.createQuery("SELECT a FROM Authenticator a WHERE a.username = :username", Authenticator.class)
                    .setParameter("username", username)
                    .getResultStream()
                    .findFirst()
                    .orElseThrow(() -> new APIException(404, "User not found"));
        }
    }
    
}