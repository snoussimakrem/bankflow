package com.bankflow.service;

import com.bankflow.dto.Views;
import com.bankflow.exception.ApiException;
import com.bankflow.model.Account;
import com.bankflow.model.AppUser;
import com.bankflow.model.Enums;
import com.bankflow.repo.AccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AccountService {
    private final AccountRepository accounts;
    private final CurrentUser current;

    public AccountService(AccountRepository accounts, CurrentUser current) {
        this.accounts = accounts;
        this.current = current;
    }

    @Transactional
    public Views.AccountView create() {
        AppUser user = current.get();
        Account account = new Account();
        account.owner = user;
        account.accountNumber = "BF" + UUID.randomUUID().toString().replace("-", "").substring(0, 18).toUpperCase();
        accounts.save(account);
        return Views.AccountView.of(account);
    }

    @Transactional(readOnly = true)
    public List<Views.AccountView> mine() {
        return accounts.findByOwnerId(current.get().id).stream()
                .map(Views.AccountView::of)
                .toList();
    }

    @Transactional(readOnly = true)
    public Views.AccountView one(Long id) {
        return Views.AccountView.of(owned(id));
    }

    public Account owned(Long id) {
        AppUser user = current.get();
        Account account = accounts.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found"));
        if (!account.owner.id.equals(user.id)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Account belongs to another user");
        }
        return account;
    }

    @Transactional
    public Views.AccountView close(Long id) {
        Account account = owned(id);
        if (account.balance.signum() != 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Balance must be zero");
        }
        if (account.status != Enums.AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "Account is not active");
        }
        account.status = Enums.AccountStatus.CLOSED;
        return Views.AccountView.of(account);
    }
}
