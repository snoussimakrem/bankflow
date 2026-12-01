package com.bankflow.dto;
import com.bankflow.model.*; import java.math.BigDecimal; import java.time.Instant;
public final class Views {private Views(){}
public record UserView(Long id,String fullName,String email,String role) {public static UserView of(AppUser u){return new UserView(u.id,u.fullName,u.email,u.role.name());}}
public record AccountView(Long id,String accountNumber,BigDecimal balance,String currency,String status,BigDecimal withdrawalLimit,BigDecimal transferLimit) {public static AccountView of(Account a){return new AccountView(a.id,a.accountNumber,a.balance,a.currency,a.status.name(),a.withdrawalLimit,a.transferLimit);}}
public record OperationView(String reference,String type,BigDecimal amount,String status,Instant createdAt,Long sourceId,Long destinationId) {public static OperationView of(BankOperation o){return new OperationView(o.reference,o.type.name(),o.amount,o.status.name(),o.createdAt,o.source==null?null:o.source.id,o.destination==null?null:o.destination.id);}}
public record BeneficiaryView(Long id,Long targetAccountId,String nickname) {public static BeneficiaryView of(Beneficiary b){return new BeneficiaryView(b.id,b.target.id,b.nickname);}}
public record NotificationView(Long id,String message,boolean read,Instant createdAt) {public static NotificationView of(BankNotification n){return new NotificationView(n.id,n.message,n.isRead,n.createdAt);}}
}
