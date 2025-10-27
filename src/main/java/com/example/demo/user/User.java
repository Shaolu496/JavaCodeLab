// 新增 JPA Entity User
package com.example.demo.user;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "users", uniqueConstraints = {@UniqueConstraint(columnNames = "email")})
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    // store hashed password
    @Column(nullable = false)
    private String password;

    // optional display name
    private String name;

}

