package com.bankflow.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="accounts") public class Account {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
@Column(nullable=false,unique=true) public String accountNumber;
@ManyToOne(optional=false) public AppUser owner;
@Column(nullable=false,precision=19,scale=2) public BigDecimal balance=BigDecimal.ZERO.setScale(2);
@Column(nullable=false) public String currency="TND";
@Enumerated(EnumType.STRING) @Column(nullable=false) public Enums.AccountStatus status=Enums.AccountStatus.ACTIVE;
@Column(nullable=false,precision=19,scale=2) public BigDecimal withdrawalLimit=new BigDecimal("1000.00");
@Column(nullable=false,precision=19,scale=2) public BigDecimal transferLimit=new BigDecimal("5000.00");
@Version public long version;
}
