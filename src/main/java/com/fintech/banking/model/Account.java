package com.fintech.banking.model;

import com.fintech.banking.model.enums.AccountStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record Account(Long id,
                      Long customer_id,
                      String accountNumber,
                      BigDecimal balance,
                      String currency,
                      AccountStatus status,
                      OffsetDateTime createdAt) {
}
