package com.bankflow.controller;
import com.bankflow.dto.*;import com.bankflow.service.*;import jakarta.validation.Valid;import org.springframework.web.bind.annotation.*;import org.springframework.http.*;
@RestController @RequestMapping("/api") public class TransferController {private final BankingService bank;public TransferController(BankingService bank){this.bank=bank;}
@PostMapping("/transfers") @ResponseStatus(HttpStatus.CREATED) public Views.OperationView transfer(@Valid @RequestBody Requests.Transfer r,@RequestHeader("Idempotency-Key") String key){return bank.transfer(r,key);}
@GetMapping("/transactions/{reference}") public Views.OperationView one(@PathVariable String reference){return bank.byReference(reference);}
}
