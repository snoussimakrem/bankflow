package com.bankflow.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public final class Requests {
private Requests() {}
public record Register(@NotBlank String fullName,@Email @NotBlank String email,@Size(min=8) String password) {}
public record Login(@Email @NotBlank String email,@NotBlank String password) {}
public record Profile(@NotBlank String fullName) {}
public record Password(@NotBlank String currentPassword,@Size(min=8) String newPassword) {}
public record Amount(@NotNull @DecimalMin("0.01") @Digits(integer=17,fraction=2) BigDecimal amount) {}
public record Transfer(@NotNull Long sourceId,@NotNull Long destinationId,@NotNull @DecimalMin("0.01") @Digits(integer=17,fraction=2) BigDecimal amount) {}
public record BeneficiaryInput(@NotNull Long targetAccountId,@NotBlank String nickname) {}
public record Limits(@NotNull @DecimalMin("0.00") BigDecimal withdrawalLimit,@NotNull @DecimalMin("0.00") BigDecimal transferLimit) {}
public record Block(@NotBlank String reason) {}
}
