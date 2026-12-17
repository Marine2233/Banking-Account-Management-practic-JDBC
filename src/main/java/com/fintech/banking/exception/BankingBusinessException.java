package com.fintech.banking.exception;

public class BankingBusinessException extends RuntimeException {
    public BankingBusinessException(String message) {
        super(message);
    }
}
