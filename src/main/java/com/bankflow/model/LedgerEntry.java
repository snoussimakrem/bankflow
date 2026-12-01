package com.bankflow.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="ledger_entries") public class LedgerEntry {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
@ManyToOne(optional=false) public BankOperation operation;
@ManyToOne(optional=false) public Account account;
@Enumerated(EnumType.STRING) @Column(nullable=false) public Enums.EntryDirection direction;
@Column(nullable=false,precision=19,scale=2) public BigDecimal amount;
}
