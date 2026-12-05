package com.bankflow.model;

public final class Enums {
    private Enums() {}

    public enum AccountStatus { ACTIVE, CLOSED }

    public enum OperationType { DEPOSIT, WITHDRAWAL, TRANSFER }

    public enum OperationStatus { COMPLETED }
}
