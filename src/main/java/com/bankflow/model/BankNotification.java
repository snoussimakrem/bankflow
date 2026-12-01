package com.bankflow.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="bank_notifications") public class BankNotification {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
@ManyToOne(optional=false) public AppUser user;
@Column(nullable=false) public String message;
@Column(nullable=false) public boolean isRead=false;
@Column(nullable=false) public Instant createdAt=Instant.now();
}
