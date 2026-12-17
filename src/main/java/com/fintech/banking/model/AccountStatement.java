package com.fintech.banking.model;

import com.fintech.banking.model.enums.OperationType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

public record AccountStatement(
        Account account,
        OffsetDateTime from,
        OffsetDateTime to,
        Map<OperationType, BigDecimal> totalsByType,
        List<Operation> operations
) {
}