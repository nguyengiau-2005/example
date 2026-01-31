package com.letruonganhkiet.example.model;

import jakarta.persistence.*;
import lombok.*; // Import Lombok



@Entity
@Table(name = "roles")

@Getter 
@Setter 
@AllArgsConstructor
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false, unique = true)
    private ERole name; // enum ROLE_USER, ROLE_EMPLOYEE, ROLE_ADMIN

    // Constructor không tham số
    public Role() {}

    // Constructor có tham số
    public Role(ERole name) {
        this.name = name;
    }

}
