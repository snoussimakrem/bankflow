package com.bankflow.repo;
import com.bankflow.model.AuditLog; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface AuditRepository extends JpaRepository<AuditLog,Long> { List<AuditLog> findAllByOrderByCreatedAtDesc(); }
