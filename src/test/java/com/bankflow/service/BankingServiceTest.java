package com.bankflow.service;

import com.bankflow.dto.Requests;
import com.bankflow.dto.Views;
import com.bankflow.exception.ApiException;
import com.bankflow.model.Account;
import com.bankflow.model.AppUser;
import com.bankflow.model.BankOperation;
import com.bankflow.model.Enums;
import com.bankflow.model.IdempotencyRecord;
import com.bankflow.model.LedgerEntry;
import com.bankflow.repo.AccountRepository;
import com.bankflow.repo.EntryRepository;
import com.bankflow.repo.IdempotencyRepository;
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
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BankingServiceTest {

    @Mock
    private AccountRepository accounts;

    @Mock
    private OperationRepository operations;

    @Mock
    private EntryRepository entries;

    @Mock
    private IdempotencyRepository keys;

    @Mock
    private CurrentUser current;

    @Mock
    private NotificationService notifications;

    @Mock
    private AuditService audit;

    @InjectMocks
    private BankingService service;

    private AppUser alice;
    private AppUser bob;
    private AppUser admin;

    @BeforeEach
    void setUp() {
        alice = user(1L, "alice@example.com", Enums.Role.CLIENT);
        bob = user(2L, "bob@example.com", Enums.Role.CLIENT);
        admin = user(3L, "admin@example.com", Enums.Role.ADMIN);
    }

    @Test
    void depositCreditsBalanceSavesLedgerAuditAndNotification() {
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
        verify(entries).save(any(LedgerEntry.class));
        verify(audit).log(eq(alice.email), eq("DEPOSIT"), eq(view.reference()));
        verify(notifications).schedule(alice.id, "Deposit completed: 50.50 TND");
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
    void withdrawDebitsBalanceWhenWithinBalanceAndDailyLimit() {
        Account acc = account(10L, alice, "500.00", Enums.AccountStatus.ACTIVE);
        acc.withdrawalLimit = new BigDecimal("300.00");

        BankOperation earlierToday = new BankOperation();
        earlierToday.type = Enums.OperationType.WITHDRAWAL;
        earlierToday.source = acc;
        earlierToday.amount = new BigDecimal("100.00");
        earlierToday.createdAt = Instant.now();

        when(current.get()).thenReturn(alice);
        when(accounts.lockById(10L)).thenReturn(Optional.of(acc));
        when(operations.findBySourceIdOrDestinationIdOrderByCreatedAtDesc(10L, 10L)).thenReturn(List.of(earlierToday));
        when(operations.save(any(BankOperation.class))).thenAnswer(inv -> inv.getArgument(0));

        Views.OperationView view = service.withdraw(10L, new BigDecimal("150.00"));

        assertThat(acc.balance).isEqualByComparingTo("350.00");
        assertThat(view.type()).isEqualTo("WITHDRAWAL");
        verify(entries).save(any(LedgerEntry.class));
        verify(notifications).schedule(alice.id, "Withdrawal completed: 150.00 TND");
    }

    @Test
    void withdrawRejectsInsufficientBalanceOrExceededDailyLimit() {
        Account acc = account(10L, alice, "100.00", Enums.AccountStatus.ACTIVE);
        when(current.get()).thenReturn(alice);
        when(accounts.lockById(10L)).thenReturn(Optional.of(acc));

        assertThatThrownBy(() -> service.withdraw(10L, new BigDecimal("150.00")))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.CONFLICT));

        acc.balance = new BigDecimal("2000.00");
        acc.withdrawalLimit = new BigDecimal("200.00");
        BankOperation earlierToday = new BankOperation();
        earlierToday.type = Enums.OperationType.WITHDRAWAL;
        earlierToday.source = acc;
        earlierToday.amount = new BigDecimal("150.00");
        earlierToday.createdAt = Instant.now();
        when(operations.findBySourceIdOrDestinationIdOrderByCreatedAtDesc(10L, 10L)).thenReturn(List.of(earlierToday));

        assertThatThrownBy(() -> service.withdraw(10L, new BigDecimal("60.00")))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void transferLocksInAscendingIdOrderUpdatesBalancesAndSavesIdempotency() {
        Account src = account(20L, alice, "500.00", Enums.AccountStatus.ACTIVE);
        Account dst = account(5L, bob, "100.00", Enums.AccountStatus.ACTIVE);

        when(current.get()).thenReturn(alice);
        when(keys.findByUserIdAndRequestKey(alice.id, "key-1")).thenReturn(Optional.empty());
        when(accounts.lockById(5L)).thenReturn(Optional.of(dst));
        when(accounts.lockById(20L)).thenReturn(Optional.of(src));
        when(operations.findBySourceIdOrDestinationIdOrderByCreatedAtDesc(20L, 20L)).thenReturn(List.of());
        when(operations.save(any(BankOperation.class))).thenAnswer(inv -> inv.getArgument(0));

        Views.OperationView view = service.transfer(
                new Requests.Transfer(20L, 5L, new BigDecimal("125.00")), "key-1");

        InOrder order = inOrder(accounts);
        order.verify(accounts).lockById(5L);
        order.verify(accounts).lockById(20L);

        assertThat(src.balance).isEqualByComparingTo("375.00");
        assertThat(dst.balance).isEqualByComparingTo("225.00");
        assertThat(view.sourceId()).isEqualTo(20L);
        assertThat(view.destinationId()).isEqualTo(5L);
        verify(keys).save(any(IdempotencyRecord.class));
        verify(notifications).schedule(alice.id, "Transfer sent: 125.00 TND");
        verify(notifications).schedule(bob.id, "Transfer received: 125.00 TND");
    }

    @Test
    void transferReturnsPreviousOperationOnIdempotentReplayAndRejectsHashMismatch() {
        Account src = account(10L, alice, "500.00", Enums.AccountStatus.ACTIVE);
        Account dst = account(20L, bob, "100.00", Enums.AccountStatus.ACTIVE);

        IdempotencyRecord existing = new IdempotencyRecord();
        existing.user = alice;
        existing.requestKey = "key-1";
        existing.requestHash = "10:20:50.00";
        existing.operationReference = "TX-abc";

        BankOperation savedOp = new BankOperation();
        savedOp.reference = "TX-abc";
        savedOp.type = Enums.OperationType.TRANSFER;
        savedOp.amount = new BigDecimal("50.00");
        savedOp.source = src;
        savedOp.destination = dst;

        when(current.get()).thenReturn(alice);
        when(keys.findByUserIdAndRequestKey(alice.id, "key-1")).thenReturn(Optional.of(existing));
        when(operations.findByReference("TX-abc")).thenReturn(Optional.of(savedOp));

        Views.OperationView replay = service.transfer(
                new Requests.Transfer(10L, 20L, new BigDecimal("50.00")), "key-1");
        assertThat(replay.reference()).isEqualTo("TX-abc");
        verify(accounts, never()).lockById(any());

        assertThatThrownBy(() -> service.transfer(
                new Requests.Transfer(10L, 20L, new BigDecimal("75.00")), "key-1"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void transferValidatesSameAccountAndIdempotencyKey() {
        when(current.get()).thenReturn(alice);

        assertThatThrownBy(() -> service.transfer(
                new Requests.Transfer(10L, 10L, new BigDecimal("10.00")), "key-1"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> service.transfer(
                new Requests.Transfer(10L, 20L, new BigDecimal("10.00")), "   "))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.BAD_REQUEST));

        String tooLong = "x".repeat(129);
        assertThatThrownBy(() -> service.transfer(
                new Requests.Transfer(10L, 20L, new BigDecimal("10.00")), tooLong))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void byReferenceAllowsSourceOwnerDestinationOwnerAndAdminOnly() {
        Account src = account(10L, alice, "100.00", Enums.AccountStatus.ACTIVE);
        Account dst = account(20L, bob, "100.00", Enums.AccountStatus.ACTIVE);
        BankOperation op = new BankOperation();
        op.reference = "TX-1";
        op.type = Enums.OperationType.TRANSFER;
        op.amount = new BigDecimal("10.00");
        op.source = src;
        op.destination = dst;

        AppUser outsider = user(4L, "outsider@example.com", Enums.Role.CLIENT);
        when(operations.findByReference("TX-1")).thenReturn(Optional.of(op));

        when(current.get()).thenReturn(alice);
        assertThat(service.byReference("TX-1").reference()).isEqualTo("TX-1");

        when(current.get()).thenReturn(bob);
        assertThat(service.byReference("TX-1").reference()).isEqualTo("TX-1");

        when(current.get()).thenReturn(admin);
        assertThat(service.byReference("TX-1").reference()).isEqualTo("TX-1");

        when(current.get()).thenReturn(outsider);
        assertThatThrownBy(() -> service.byReference("TX-1"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void statisticsAggregatesIncomingAndOutgoingAmounts() {
        Account acc = account(10L, alice, "250.00", Enums.AccountStatus.ACTIVE);
        Account other = account(20L, bob, "100.00", Enums.AccountStatus.ACTIVE);

        BankOperation dep = new BankOperation();
        dep.type = Enums.OperationType.DEPOSIT;
        dep.destination = acc;
        dep.amount = new BigDecimal("300.00");

        BankOperation wd = new BankOperation();
        wd.type = Enums.OperationType.WITHDRAWAL;
        wd.source = acc;
        wd.amount = new BigDecimal("50.00");

        BankOperation trIn = new BankOperation();
        trIn.type = Enums.OperationType.TRANSFER;
        trIn.source = other;
        trIn.destination = acc;
        trIn.amount = new BigDecimal("25.00");

        when(accounts.findById(10L)).thenReturn(Optional.of(acc));
        when(current.get()).thenReturn(alice);
        when(operations.findBySourceIdOrDestinationIdOrderByCreatedAtDesc(10L, 10L))
                .thenReturn(List.of(dep, wd, trIn));

        Map<String, Object> stats = service.statistics(10L);

        assertThat(stats.get("accountId")).isEqualTo(10L);
        assertThat((BigDecimal) stats.get("balance")).isEqualByComparingTo("250.00");
        assertThat(stats.get("operationCount")).isEqualTo(3);
        assertThat((BigDecimal) stats.get("incoming")).isEqualByComparingTo("325.00");
        assertThat((BigDecimal) stats.get("outgoing")).isEqualByComparingTo("50.00");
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
