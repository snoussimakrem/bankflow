package com.bankflow.repo;
import com.bankflow.model.BankNotification; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface NotificationRepository extends JpaRepository<BankNotification,Long> { List<BankNotification> findByUserIdOrderByCreatedAtDesc(Long userId); Optional<BankNotification> findByIdAndUserId(Long id,Long userId); }
