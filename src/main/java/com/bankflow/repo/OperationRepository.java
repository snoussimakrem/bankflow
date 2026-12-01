package com.bankflow.repo;
import com.bankflow.model.BankOperation; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface OperationRepository extends JpaRepository<BankOperation,Long> { List<BankOperation> findBySourceIdOrDestinationIdOrderByCreatedAtDesc(Long sourceId, Long destinationId); Optional<BankOperation> findByReference(String reference); }
