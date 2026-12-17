package com.fintech.banking.repository.jdbc;

import com.fintech.banking.exception.DataSqlException;
import com.fintech.banking.model.Operation;
import com.fintech.banking.model.enums.OperationType;
import com.fintech.banking.repository.OperationRepository;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class JDBCOperationRepository implements OperationRepository {
    private final DataSource source;

    public JDBCOperationRepository(DataSource source){
        this.source = source;
    }

    @Override
    public Operation save(Connection connection, Operation operation) {
        String save = "insert into operations(account_id,type_operation,amount,transfer_id)values(?,?,?,?)returning *;";
        try(PreparedStatement statement = connection.prepareStatement(save)){
            statement.setLong(1,operation.accountId());
            statement.setString(2,operation.operationType().name());
            statement.setBigDecimal(3,operation.amount());
            statement.setObject(4,operation.transferId());

            try (ResultSet set = statement.executeQuery()){
                if (set.next()) {
                    return map(set);
                } else {
                    throw new DataSqlException("Не удалось сохранить операцию: пустой ответ БД", null);
                }
            }

        }catch (SQLException e){
            throw new DataSqlException("Ошибка сохранения ",e);
        }
    }

    @Override
    public void saveAllBatch(Connection connection, List<Operation> operations) {
        if (operations == null || operations.isEmpty()) {
            return;
        }

        String sql = "insert into operations (account_id, type_operation, amount, transfer_id) values (?, ?, ?, ?)";
        try(PreparedStatement statement = connection.prepareStatement(sql)){
            for (Operation operation : operations) {
                statement.setLong(1, operation.accountId());
                statement.setString(2, operation.operationType().name());
                statement.setBigDecimal(3, operation.amount());
                statement.setObject(4, operation.transferId());
                statement.addBatch();
            }
            int [] sizeBatch = statement.executeBatch();
            if (sizeBatch.length != operations.size()){
                throw new DataSqlException("Ожидалась вставка " + operations.size() + " записей, выполнено: " + sizeBatch.length,null);
            }
        }catch (SQLException e){
            throw new DataSqlException("Ошибка вставки данных ",e);
        }
    }

    @Override
    public List<Operation> findByAccountIdAndPeriod(long accountId, OffsetDateTime from, OffsetDateTime to) {
        String sql = "Select * from operations where account_id = ? and created_at >= ? and created_at <= ? order by created_at desc;";
        try(Connection connection = source.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)){
            statement.setLong(1,accountId);
            statement.setObject(2,from);
            statement.setObject(3,to);

            try(ResultSet resultSet = statement.executeQuery()){
                List<Operation> operations = new ArrayList<>();
                while (resultSet.next()){
                    operations.add(map(resultSet));
                }
                return operations;
            }
        }catch (SQLException e){
            throw new DataSqlException("Ошибка выборки ",e);
        }
    }
private Operation map(ResultSet set){
        if (set == null){
            throw new DataSqlException("Result set is null ",null);
        }
        try{
            Long id = set.getLong("id");
            Long accountId = set.getLong("account_id");
            OperationType operationType = OperationType.valueOf(set.getString("type_operation"));
            BigDecimal amount = set.getBigDecimal("amount");
            UUID transferId = set.getObject("transfer_id", UUID.class);
            OffsetDateTime createdAt = set.getObject("created_at",OffsetDateTime.class);
            return new Operation(id,accountId,operationType,amount,transferId,createdAt);
        }catch (SQLException e){
            throw new DataSqlException("Ошибка маппинга ",e);
        }
    }
}

