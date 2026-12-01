package com.bankflow.controller;
import com.bankflow.dto.*;import com.bankflow.service.*;import jakarta.validation.Valid;import org.springframework.web.bind.annotation.*;import org.springframework.http.*;import java.util.*;
@RestController @RequestMapping("/api/accounts") public class AccountController {
private final AccountService accounts;private final BankingService bank;
public AccountController(AccountService accounts,BankingService bank){this.accounts=accounts;this.bank=bank;}
@PostMapping @ResponseStatus(HttpStatus.CREATED) public Views.AccountView create(){return accounts.create();}
@GetMapping public List<Views.AccountView> mine(){return accounts.mine();}
@GetMapping("/{id}") public Views.AccountView one(@PathVariable Long id){return accounts.one(id);}
@GetMapping("/{id}/balance") public Map<String,Object> balance(@PathVariable Long id){return Map.of("balance",accounts.one(id).balance(),"currency","TND");}
@PatchMapping("/{id}/close") public Views.AccountView close(@PathVariable Long id){return accounts.close(id);}
@PostMapping("/{id}/deposits") @ResponseStatus(HttpStatus.CREATED) public Views.OperationView deposit(@PathVariable Long id,@Valid @RequestBody Requests.Amount r){return bank.deposit(id,r.amount());}
@PostMapping("/{id}/withdrawals") @ResponseStatus(HttpStatus.CREATED) public Views.OperationView withdraw(@PathVariable Long id,@Valid @RequestBody Requests.Amount r){return bank.withdraw(id,r.amount());}
@GetMapping("/{id}/transactions") public List<Views.OperationView> history(@PathVariable Long id){return bank.history(id);}
@GetMapping("/{id}/limits") public Map<String,Object> limits(@PathVariable Long id){var a=accounts.one(id);return Map.of("withdrawalLimit",a.withdrawalLimit(),"transferLimit",a.transferLimit());}
@PutMapping("/{id}/limits") public Views.AccountView limits(@PathVariable Long id,@Valid @RequestBody Requests.Limits r){return accounts.setLimits(id,r);}
@GetMapping("/{id}/statistics") public Map<String,Object> statistics(@PathVariable Long id){return bank.statistics(id);}
}
