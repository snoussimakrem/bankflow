package com.bankflow.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
@Entity @Table(name="bank_operations") public class BankOperation {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
@Column(nullable=false,unique=true) public String reference;
@Enumerated(EnumType.STRING) @Column(nullable=false) public Enums.OperationType type;
@Enumerated(EnumType.STRING) @Column(nullable=false) public Enums.OperationStatus status=Enums.OperationStatus.COMPLETED;
@Column(nullable=false,precision=19,scale=2) public BigDecimal amount;
@Column(nullable=false) public Instant createdAt=Instant.now();
@ManyToOne public Account source;
@ManyToOne public Account destination;
}
