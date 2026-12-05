package com.bankflow.service;

import com.bankflow.dto.Requests;
import com.bankflow.dto.Views;
import com.bankflow.exception.ApiException;
import com.bankflow.model.Account;
import com.bankflow.model.AppUser;
import com.bankflow.model.BankOperation;
import com.bankflow.model.Enums;
import com.bankflow.repo.AccountRepository;
import com.bankflow.repo.OperationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class BankingService {
    private final AccountRepository accounts;
    private final OperationRepository operations;
    private final CurrentUser current;

    public BankingService(AccountRepository accounts, OperationRepository operations, CurrentUser current) {
        this.accounts = accounts;
        this.operations = operations;
        this.current = current;
    }

    private Account locked(Long id) {
        return accounts.lockById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found"));
    }

    private void authorized(Account account, AppUser user) {
        if (!account.owner.id.equals(user.id)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your account");
        }
    }

    private void active(Account account) {
        if (account.status != Enums.AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "Account not active");
        }
    }

    private BigDecimal normalizeAmount(BigDecimal requested) {
        if (requested == null || requested.signum() <= 0 || requested.scale() > 2 || requested.precision() > 19) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid amount");
        }
        return requested.setScale(2);
    }

    private BankOperation saveOperation(Enums.OperationType type, BigDecimal amount, Account src, Account dst) {
        BankOperation op = new BankOperation();
        op.reference = "TX-" + UUID.randomUUID();
        op.type = type;
        op.amount = amount;
        op.source = src;
        op.destination = dst;
        return operations.save(op);
    }

    @Transactional
    public Views.OperationView deposit(Long id, BigDecimal requested) {
        BigDecimal sum = normalizeAmount(requested);
        AppUser user = current.get();
        Account account = locked(id);
        authorized(account, user);
        active(account);

        account.balance = account.balance.add(sum);
        BankOperation op = saveOperation(Enums.OperationType.DEPOSIT, sum, null, account);
        return Views.OperationView.of(op);
    }

    @Transactional
    public Views.OperationView withdraw(Long id, BigDecimal requested) {
        BigDecimal sum = normalizeAmount(requested);
        AppUser user = current.get();
        Account account = locked(id);
        authorized(account, user);
        active(account);

        if (account.balance.compareTo(sum) < 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Insufficient balance");
        }

        account.balance = account.balance.subtract(sum);
        BankOperation op = saveOperation(Enums.OperationType.WITHDRAWAL, sum, account, null);
        return Views.OperationView.of(op);
    }

    @Transactional
    public Views.OperationView transfer(Requests.Transfer input) {
        AppUser user = current.get();
        BigDecimal sum = normalizeAmount(input.amount());
        if (input.sourceId().equals(input.destinationId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Source and destination must differ");
        }

        // Lock in ascending ID order to avoid deadlocks.
        Account first = locked(Math.min(input.sourceId(), input.destinationId()));
        Account second = locked(Math.max(input.sourceId(), input.destinationId()));
        Account src = first.id.equals(input.sourceId()) ? first : second;
        Account dst = first.id.equals(input.destinationId()) ? first : second;

        authorized(src, user);
        active(src);
        active(dst);

        if (src.balance.compareTo(sum) < 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Insufficient balance");
        }

        src.balance = src.balance.subtract(sum);
        dst.balance = dst.balance.add(sum);
        BankOperation op = saveOperation(Enums.OperationType.TRANSFER, sum, src, dst);
        return Views.OperationView.of(op);
    }

    @Transactional(readOnly = true)
    public List<Views.OperationView> history(Long accountId) {
        Account account = accounts.findById(accountId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found"));
        authorized(account, current.get());
        return operations.findBySourceIdOrDestinationIdOrderByCreatedAtDesc(accountId, accountId)
                .stream()
                .map(Views.OperationView::of)
                .toList();
    }
}
