package com.bankflow.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="audit_logs") public class AuditLog {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
@Column(nullable=false) public String actor;
@Column(nullable=false) public String action;
@Column(nullable=false) public String detail;
@Column(nullable=false) public Instant createdAt=Instant.now();
}
