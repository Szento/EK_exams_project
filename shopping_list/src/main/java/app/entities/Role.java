package app.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity 
@Table (name = "roles")
@Getter 
@NoArgsConstructor 
public class Role {
    @Id 
    private String name;
    
    public Role(String name){
        this.name = name;
    }
}
