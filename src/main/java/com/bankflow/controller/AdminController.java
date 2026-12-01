package com.bankflow.controller;
import com.bankflow.dto.*;import com.bankflow.repo.*;import com.bankflow.service.*;import jakarta.validation.Valid;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/admin") public class AdminController {private final AccountService accounts;private final AuditRepository audits;private final AccountRepository accountRepo;private final OperationRepository operations;
public AdminController(AccountService accounts,AuditRepository audits,AccountRepository accountRepo,OperationRepository operations){this.accounts=accounts;this.audits=audits;this.accountRepo=accountRepo;this.operations=operations;}
@PatchMapping("/accounts/{id}/block") public Views.AccountView block(@PathVariable Long id,@Valid @RequestBody Requests.Block r){return accounts.setBlocked(id,true,r.reason());}
@PatchMapping("/accounts/{id}/unblock") public Views.AccountView unblock(@PathVariable Long id){return accounts.setBlocked(id,false,"Unblocked by admin");}
@GetMapping("/audit-logs") public List<Map<String,Object>> audit(){return audits.findAllByOrderByCreatedAtDesc().stream().map(a->Map.<String,Object>of("id",a.id,"actor",a.actor,"action",a.action,"detail",a.detail,"createdAt",a.createdAt)).toList();}
@GetMapping("/statistics") public Map<String,Object> statistics(){return Map.of("accountCount",accountRepo.count(),"operationCount",operations.count());}
}
