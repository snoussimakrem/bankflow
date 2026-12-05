package com.bankflow.controller;

import com.bankflow.dto.Requests;
import com.bankflow.dto.Views;
import com.bankflow.service.AccountService;
import com.bankflow.service.BankingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {
    private final AccountService accounts;
    private final BankingService bank;

    public AccountController(AccountService accounts, BankingService bank) {
        this.accounts = accounts;
        this.bank = bank;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Views.AccountView create() {
        return accounts.create();
    }

    @GetMapping
    public List<Views.AccountView> mine() {
        return accounts.mine();
    }

    @GetMapping("/{id}")
    public Views.AccountView one(@PathVariable Long id) {
        return accounts.one(id);
    }

    @PatchMapping("/{id}/close")
    public Views.AccountView close(@PathVariable Long id) {
        return accounts.close(id);
    }

    @PostMapping("/{id}/deposits")
    @ResponseStatus(HttpStatus.CREATED)
    public Views.OperationView deposit(@PathVariable Long id, @Valid @RequestBody Requests.Amount req) {
        return bank.deposit(id, req.amount());
    }

    @PostMapping("/{id}/withdrawals")
    @ResponseStatus(HttpStatus.CREATED)
    public Views.OperationView withdraw(@PathVariable Long id, @Valid @RequestBody Requests.Amount req) {
        return bank.withdraw(id, req.amount());
    }

    @GetMapping("/{id}/transactions")
    public List<Views.OperationView> history(@PathVariable Long id) {
        return bank.history(id);
    }
}
