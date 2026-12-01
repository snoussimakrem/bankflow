package com.bankflow.model;
import jakarta.persistence.*;
@Entity @Table(name="app_users") public class AppUser {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
@Column(nullable=false) public String fullName;
@Column(nullable=false,unique=true) public String email;
@Column(nullable=false) public String passwordHash;
@Enumerated(EnumType.STRING) @Column(nullable=false) public Enums.Role role=Enums.Role.CLIENT;
@Column(nullable=false) public boolean enabled=true;
}
