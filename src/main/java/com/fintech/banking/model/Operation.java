package com.fintech.banking.model;

import com.fintech.banking.model.enums.OperationType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.UUID;

public record Operation(Long id,
                        Long accountId,
                        OperationType operationType,
                        BigDecimal amount,
                        UUID transferId,
                        OffsetDateTime createdAt) {
}
