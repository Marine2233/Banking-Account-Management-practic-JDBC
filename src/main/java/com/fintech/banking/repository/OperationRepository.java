package com.fintech.banking.repository;
import com.fintech.banking.model.Operation;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;

public interface OperationRepository {
    Operation save(Connection connection,Operation operation);
    void saveAllBatch(Connection connection,List<Operation>operations);
    List<Operation>findByAccountIdAndPeriod(long accountId, OffsetDateTime from, OffsetDateTime to);

}
