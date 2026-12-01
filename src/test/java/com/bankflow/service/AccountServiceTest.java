package com.bankflow.service;

import com.bankflow.dto.Requests;
import com.bankflow.dto.Views;
import com.bankflow.exception.ApiException;
import com.bankflow.model.Account;
import com.bankflow.model.AppUser;
import com.bankflow.model.Enums;
import com.bankflow.repo.AccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accounts;

    @Mock
    private CurrentUser current;

    @Mock
    private AuditService audit;

    @InjectMocks
    private AccountService service;

    private AppUser client;
    private AppUser otherClient;
    private AppUser admin;

    @BeforeEach
    void setUp() {
        client = user(1L, "client@example.com", Enums.Role.CLIENT);
        otherClient = user(2L, "other@example.com", Enums.Role.CLIENT);
        admin = user(3L, "admin@example.com", Enums.Role.ADMIN);
    }

    @Test
    void createInitializesActiveZeroBalanceAccountAndLogsAudit() {
        when(current.get()).thenReturn(client);
        when(accounts.save(any(Account.class))).thenAnswer(inv -> {
            Account a = inv.getArgument(0);
            a.id = 10L;
            return a;
        });

        Views.AccountView view = service.create();

        assertThat(view.id()).isEqualTo(10L);
        assertThat(view.accountNumber()).startsWith("BF").hasSize(20);
        assertThat(view.balance()).isEqualByComparingTo("0.00");
        assertThat(view.currency()).isEqualTo("TND");
        assertThat(view.status()).isEqualTo("ACTIVE");
        verify(audit).log(client.email, "ACCOUNT_CREATED", view.accountNumber());
    }

    @Test
    void mineReturnsCurrentUserAccounts() {
        Account a = account(11L, client, "0.00", Enums.AccountStatus.ACTIVE);
        when(current.get()).thenReturn(client);
        when(accounts.findByOwnerId(client.id)).thenReturn(List.of(a));

        List<Views.AccountView> result = service.mine();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(11L);
    }

    @Test
    void oneAllowsOwnerAndAdminButForbidsOtherClient() {
        Account a = account(11L, client, "50.00", Enums.AccountStatus.ACTIVE);
        when(accounts.findById(11L)).thenReturn(Optional.of(a));

        when(current.get()).thenReturn(client);
        assertThat(service.one(11L).id()).isEqualTo(11L);

        when(current.get()).thenReturn(admin);
        assertThat(service.one(11L).id()).isEqualTo(11L);

        when(current.get()).thenReturn(otherClient);
        assertThatThrownBy(() -> service.one(11L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void oneThrowsNotFoundWhenAccountMissing() {
        when(current.get()).thenReturn(client);
        when(accounts.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.one(99L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void closeSucceedsWhenActiveAndZeroBalance() {
        Account a = account(11L, client, "0.00", Enums.AccountStatus.ACTIVE);
        when(current.get()).thenReturn(client);
        when(accounts.findById(11L)).thenReturn(Optional.of(a));

        Views.AccountView view = service.close(11L);

        assertThat(view.status()).isEqualTo("CLOSED");
        assertThat(a.status).isEqualTo(Enums.AccountStatus.CLOSED);
        verify(audit).log(client.email, "ACCOUNT_CLOSED", a.accountNumber);
    }

    @Test
    void closeRejectsPositiveBalanceOrInactiveAccount() {
        Account funded = account(11L, client, "10.00", Enums.AccountStatus.ACTIVE);
        when(current.get()).thenReturn(client);
        when(accounts.findById(11L)).thenReturn(Optional.of(funded));

        assertThatThrownBy(() -> service.close(11L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.CONFLICT));

        Account blocked = account(12L, client, "0.00", Enums.AccountStatus.BLOCKED);
        when(accounts.findById(12L)).thenReturn(Optional.of(blocked));

        assertThatThrownBy(() -> service.close(12L))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void setLimitsRequiresAdminRole() {
        Account a = account(11L, client, "0.00", Enums.AccountStatus.ACTIVE);
        when(accounts.findById(11L)).thenReturn(Optional.of(a));
        Requests.Limits limits = new Requests.Limits(new BigDecimal("2000.00"), new BigDecimal("8000.00"));

        when(current.get()).thenReturn(client);
        assertThatThrownBy(() -> service.setLimits(11L, limits))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.FORBIDDEN));

        when(current.get()).thenReturn(admin);
        Views.AccountView updated = service.setLimits(11L, limits);
        assertThat(updated.withdrawalLimit()).isEqualByComparingTo("2000.00");
        assertThat(updated.transferLimit()).isEqualByComparingTo("8000.00");
        verify(audit).log(admin.email, "LIMITS_CHANGED", a.accountNumber);
    }

    @Test
    void setBlockedUpdatesStatusAndRejectsClosedAccount() {
        Account active = account(11L, client, "0.00", Enums.AccountStatus.ACTIVE);
        when(current.get()).thenReturn(admin);
        when(accounts.findById(11L)).thenReturn(Optional.of(active));

        Views.AccountView blockedView = service.setBlocked(11L, true, "Fraud check");
        assertThat(blockedView.status()).isEqualTo("BLOCKED");
        verify(audit).log(admin.email, "ACCOUNT_BLOCKED", active.accountNumber + " Fraud check");

        Views.AccountView unblockedView = service.setBlocked(11L, false, "Cleared");
        assertThat(unblockedView.status()).isEqualTo("ACTIVE");
        verify(audit).log(admin.email, "ACCOUNT_UNBLOCKED", active.accountNumber + " Cleared");

        Account closed = account(12L, client, "0.00", Enums.AccountStatus.CLOSED);
        when(accounts.findById(12L)).thenReturn(Optional.of(closed));
        assertThatThrownBy(() -> service.setBlocked(12L, true, "Reason"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.CONFLICT));
    }

    private static AppUser user(Long id, String email, Enums.Role role) {
        AppUser u = new AppUser();
        u.id = id;
        u.email = email;
        u.fullName = email;
        u.role = role;
        return u;
    }

    private static Account account(Long id, AppUser owner, String balance, Enums.AccountStatus status) {
        Account a = new Account();
        a.id = id;
        a.owner = owner;
        a.accountNumber = "BF" + id;
        a.balance = new BigDecimal(balance);
        a.status = status;
        return a;
    }
}
