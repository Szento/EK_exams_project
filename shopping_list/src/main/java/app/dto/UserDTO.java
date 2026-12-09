package app.dto;

import app.entities.User;

public record UserDTO(Long id, String username, String firstName, String lastName, String email, String phoneNumber, String city, java.util.Set<String> roles) {

    public static UserDTO fromEntity(User user){
        return new UserDTO(
            user.getId(),
            user.getAuthenticator().getUsername(),
            user.getFirstName(),
            user.getLastName(),
            user.getEmail(),
            user.getPhoneNumber(),
            user.getCity(),
            user.getAuthenticator().getRolesAsString()
        );

    }
    
}
