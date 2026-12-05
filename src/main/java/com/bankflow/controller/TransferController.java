package com.bankflow.controller;

import com.bankflow.dto.Requests;
import com.bankflow.dto.Views;
import com.bankflow.service.BankingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transfers")
public class TransferController {
    private final BankingService bank;

    public TransferController(BankingService bank) {
        this.bank = bank;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Views.OperationView transfer(@Valid @RequestBody Requests.Transfer req) {
        return bank.transfer(req);
    }
}
