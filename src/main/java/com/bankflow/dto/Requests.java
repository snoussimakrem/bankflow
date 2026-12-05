package com.bankflow.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public final class Requests {
    private Requests() {}

    public record Register(
            @NotBlank String fullName,
            @Email @NotBlank String email,
            @Size(min = 8) String password) {}

    public record Login(
            @Email @NotBlank String email,
            @NotBlank String password) {}

    public record Amount(
            @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount) {}

    public record Transfer(
            @NotNull Long sourceId,
            @NotNull Long destinationId,
            @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount) {}
}
