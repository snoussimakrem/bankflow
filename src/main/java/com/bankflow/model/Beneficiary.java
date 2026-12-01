package com.bankflow.model;
import jakarta.persistence.*;
@Entity @Table(name="beneficiaries",uniqueConstraints=@UniqueConstraint(columnNames={"owner_id","target_id"})) public class Beneficiary {
@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
@ManyToOne(optional=false) @JoinColumn(name="owner_id") public AppUser owner;
@ManyToOne(optional=false) @JoinColumn(name="target_id") public Account target;
@Column(nullable=false) public String nickname;
}
