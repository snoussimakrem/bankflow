package com.bankflow.dto;

import com.bankflow.model.*;
import java.math.BigDecimal;
import java.time.Instant;

public final class Views {
    private Views() {}

    public record UserView(Long id, String fullName, String email) {
        public static UserView of(AppUser u) {
            return new UserView(u.id, u.fullName, u.email);
        }
    }

    public record AccountView(Long id, String accountNumber, BigDecimal balance, String currency, String status) {
        public static AccountView of(Account a) {
            return new AccountView(a.id, a.accountNumber, a.balance, a.currency, a.status.name());
        }
    }

    public record OperationView(
            String reference,
            String type,
            BigDecimal amount,
            String status,
            Instant createdAt,
            Long sourceId,
            Long destinationId) {
        public static OperationView of(BankOperation o) {
            return new OperationView(
                    o.reference,
                    o.type.name(),
                    o.amount,
                    o.status.name(),
                    o.createdAt,
                    o.source == null ? null : o.source.id,
                    o.destination == null ? null : o.destination.id);
        }
    }
}
