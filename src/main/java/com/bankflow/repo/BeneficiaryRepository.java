package com.bankflow.repo;
import com.bankflow.model.Beneficiary; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface BeneficiaryRepository extends JpaRepository<Beneficiary,Long> { List<Beneficiary> findByOwnerId(Long ownerId); Optional<Beneficiary> findByIdAndOwnerId(Long id,Long ownerId); boolean existsByOwnerIdAndTargetId(Long ownerId,Long targetId); }
