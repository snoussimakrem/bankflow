package com.bankflow.repo;
import com.bankflow.model.LedgerEntry; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface EntryRepository extends JpaRepository<LedgerEntry,Long> { List<LedgerEntry> findByAccountId(Long accountId); }
