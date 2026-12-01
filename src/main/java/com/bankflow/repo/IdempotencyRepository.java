package com.bankflow.repo;
import com.bankflow.model.IdempotencyRecord; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface IdempotencyRepository extends JpaRepository<IdempotencyRecord,Long> { Optional<IdempotencyRecord> findByUserIdAndRequestKey(Long userId,String requestKey); }
