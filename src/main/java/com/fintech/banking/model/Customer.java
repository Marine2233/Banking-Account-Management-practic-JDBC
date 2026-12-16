package com.fintech.banking.model;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;

public record Customer(Long id,
                       String fullName,
                       String email,
                       OffsetDateTime created_at) {
}
