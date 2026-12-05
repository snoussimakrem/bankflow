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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BankingServiceTest {

    @Mock
    private AccountRepository accounts;

    @Mock
    private OperationRepository operations;

    @Mock
    private CurrentUser current;

    @InjectMocks
    private BankingService service;

    private AppUser alice;
    private AppUser bob;

    @BeforeEach
    void setUp() {
        alice = user(1L, "alice@example.com");
        bob = user(2L, "bob@example.com");
    }

    @Test
    void depositCreditsBalanceAndSavesOperation() {
        Account acc = account(10L, alice, "100.00", Enums.AccountStatus.ACTIVE);
        when(current.get()).thenReturn(alice);
        when(accounts.lockById(10L)).thenReturn(Optional.of(acc));
        when(operations.save(any(BankOperation.class))).thenAnswer(inv -> inv.getArgument(0));

        Views.OperationView view = service.deposit(10L, new BigDecimal("50.5"));

        assertThat(acc.balance).isEqualByComparingTo("150.50");
        assertThat(view.type()).isEqualTo("DEPOSIT");
        assertThat(view.amount()).isEqualByComparingTo("50.50");
        assertThat(view.destinationId()).isEqualTo(10L);
        assertThat(view.sourceId()).isNull();
    }

    @Test
    void depositRejectsInvalidAmounts() {
        assertThatThrownBy(() -> service.deposit(10L, null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> service.deposit(10L, BigDecimal.ZERO))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> service.deposit(10L, new BigDecimal("-5.00")))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> service.deposit(10L, new BigDecimal("10.123")))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void withdrawDebitsBalanceAndRejectsInsufficientFunds() {
        Account acc = account(10L, alice, "500.00", Enums.AccountStatus.ACTIVE);
        when(current.get()).thenReturn(alice);
        when(accounts.lockById(10L)).thenReturn(Optional.of(acc));
        when(operations.save(any(BankOperation.class))).thenAnswer(inv -> inv.getArgument(0));

        Views.OperationView view = service.withdraw(10L, new BigDecimal("150.00"));

        assertThat(acc.balance).isEqualByComparingTo("350.00");
        assertThat(view.type()).isEqualTo("WITHDRAWAL");

        assertThatThrownBy(() -> service.withdraw(10L, new BigDecimal("400.00")))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void transferLocksInAscendingIdOrderAndUpdatesBalances() {
        Account src = account(20L, alice, "500.00", Enums.AccountStatus.ACTIVE);
        Account dst = account(5L, bob, "100.00", Enums.AccountStatus.ACTIVE);

        when(current.get()).thenReturn(alice);
        when(accounts.lockById(5L)).thenReturn(Optional.of(dst));
        when(accounts.lockById(20L)).thenReturn(Optional.of(src));
        when(operations.save(any(BankOperation.class))).thenAnswer(inv -> inv.getArgument(0));

        Views.OperationView view = service.transfer(
                new Requests.Transfer(20L, 5L, new BigDecimal("125.00")));

        InOrder order = inOrder(accounts);
        order.verify(accounts).lockById(5L);
        order.verify(accounts).lockById(20L);

        assertThat(src.balance).isEqualByComparingTo("375.00");
        assertThat(dst.balance).isEqualByComparingTo("225.00");
        assertThat(view.sourceId()).isEqualTo(20L);
        assertThat(view.destinationId()).isEqualTo(5L);
    }

    @Test
    void transferRejectsSameAccount() {
        when(current.get()).thenReturn(alice);

        assertThatThrownBy(() -> service.transfer(
                new Requests.Transfer(10L, 10L, new BigDecimal("10.00"))))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    private static AppUser user(Long id, String email) {
        AppUser u = new AppUser();
        u.id = id;
        u.email = email;
        u.fullName = email;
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
