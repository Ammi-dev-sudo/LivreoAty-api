package com.example.tpe.livraison.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String firstName;

    @Column(nullable = false, length = 100)
    private String lastName;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(nullable = false, unique = true, length = 30)
    private String phone;

    @Column(length = 150)
    private String company;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private UserType userType;

    @Column(length = 100)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private UserRole role = UserRole.USER;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public User() {
    }

    public User(Long id, String firstName, String lastName, String email, String phone, String company,
            UserType userType, boolean active, LocalDateTime createdAt) {
        this(id, firstName, lastName, email, phone, company, userType, active, createdAt, null, UserRole.USER);
    }

    public User(Long id, String firstName, String lastName, String email, String phone, String company,
            UserType userType, boolean active, LocalDateTime createdAt, String password, UserRole role) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.company = company;
        this.userType = userType;
        this.active = active;
        this.createdAt = createdAt;
        this.password = password;
        this.role = role;
    }

    public Long id() {
        return id;
    }

    public String firstName() {
        return firstName;
    }

    public String lastName() {
        return lastName;
    }

    public String fullName() {
        return firstName + " " + lastName;
    }

    public String initials() {
        return (firstName.isEmpty() ? "" : firstName.substring(0, 1))
                + (lastName.isEmpty() ? "" : lastName.substring(0, 1));
    }

    public String email() {
        return email;
    }

    public String phone() {
        return phone;
    }

    public String company() {
        return company;
    }

    public UserType userType() {
        return userType;
    }

    public String password() {
        return password;
    }

    public UserRole role() {
        return role;
    }

    public String roleLabel() {
        return role == null ? "Utilisateur" : role.label();
    }

    public boolean isActive() {
        return active;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public LocalDateTime createdAt() {
        return createdAt;
    }
}