package com.fintech.banking.exception;

public class DataSqlException extends RuntimeException {
    public DataSqlException(String message, Throwable cause) {
        super(message,cause);
    }
}
