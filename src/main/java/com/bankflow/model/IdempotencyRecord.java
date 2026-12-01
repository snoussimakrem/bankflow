package com.bankflow.model;
import jakarta.persistence.*;
@Entity @Table(name="idempotency_records",uniqueConstraints=@UniqueConstraint(columnNames={"user_id","request_key"})) public class IdempotencyRecord {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
@ManyToOne(optional=false) @JoinColumn(name="user_id") public AppUser user;
@Column(name="request_key",nullable=false) public String requestKey;
@Column(nullable=false) public String requestHash;
@Column(nullable=false) public String operationReference;
}
