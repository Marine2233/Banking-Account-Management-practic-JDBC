package com.fintech.banking;

import com.fintech.banking.config.DatabaseConfig;

public class Main {
    public static void main(String[] args) {
        DatabaseConfig.migrate();

    }
}