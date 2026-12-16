package com.fintech.banking.repository.jdbc;

import com.fintech.banking.exception.DataSqlException;
import com.fintech.banking.model.Account;
import com.fintech.banking.model.enums.AccountStatus;
import com.fintech.banking.repository.AccountRepository;

import javax.net.ssl.SSLException;
import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JDBCAccountRepository implements AccountRepository {
    private final DataSource source;

    public JDBCAccountRepository(DataSource source) {
        this.source = source;
    }

    @Override
    public Account save(Account account) {
        String save = "Insert into accounts(customer_id,account_number,balance,currency,status) values(?,?,?,?,?) returning *;";
        try(Connection connection = source.getConnection();
            PreparedStatement s = connection.prepareStatement(save)){

                s.setLong(1,account.customer_id());
                s.setString(2,account.accountNumber());
                s.setBigDecimal(3,account.balance());
                s.setString(4,String.valueOf(account.currency().trim()));
                s.setString(5,String.valueOf(account.status()));

            try (ResultSet rs = s.executeQuery()){
                if (rs.next()) {
                    return mapToAccount(rs);
                } else {
                    throw new DataSqlException("Не удалось сохранить счёт: пустой ответ БД", null);
                }
            }catch (SQLException e){
                throw new DataSqlException("Ошибка сохранения ",e);
            }
        }catch (SQLException e){
            throw new DataSqlException("Ошибка соединения ",e);
        }
    }

    @Override
    public Optional<Account> findById(long id) {
        String findById = "select * from accounts where id = ?";

        try (Connection connection = source.getConnection();
        PreparedStatement statement = connection.prepareStatement(findById)){
            statement.setLong(1,id);

            try(ResultSet set = statement.executeQuery()){
                return set.next()? Optional.of(mapToAccount(set)) : Optional.empty();
            }
        }catch (SQLException e){
            throw new DataSqlException("Ошибка выборки по id ",e);
        }

    }

    @Override
    public Optional<Account> findByNumber(String accountNumber) {
        String findByNumber = "Select * from accounts where account_number = ?";
        try(Connection connection = source.getConnection();
        PreparedStatement statement =connection.prepareStatement(findByNumber)){
            statement.setString(1,accountNumber);
            try(ResultSet set = statement.executeQuery()){
                return set.next()? Optional.of(mapToAccount(set)) : Optional.empty();
            }
        }catch (SQLException e){
            throw new DataSqlException("Ошибка выборки по account_number ",e);
        }
    }

    @Override
    public List<Account> findByCustomerId(long customerId) {
        String all = "Select * from accounts where customer_id = ?";
        try (Connection connection = source.getConnection();
        PreparedStatement statement = connection.prepareStatement(all)){
            statement.setLong(1,customerId);

            try(ResultSet set = statement.executeQuery()){
                List<Account> accounts = new ArrayList<>();
                while (set.next()){
                    accounts.add(mapToAccount(set));
                }
                return accounts;
            }

        }catch (SQLException e){
            throw new DataSqlException("Ошибка выборки по customer_id ",e);
        }
    }

    @Override
    public Optional<Account> findByIdForUpdate(Connection connection, long id) {
        String forUpdate = "select * from accounts where id = ? for update;";
        try(PreparedStatement statement = connection.prepareStatement(forUpdate)){
            statement.setLong(1,id);
            try(ResultSet set =statement.executeQuery()){
                return set.next()? Optional.of(mapToAccount(set)):Optional.empty();
            }
        }catch (SQLException e){
            throw new DataSqlException("Ошибка обновления строки ",e);
        }
    }

    @Override
    public void updateBalance(Connection connection, long id, BigDecimal amount) {
        String forUpdate = "update accounts set balance = ? where id = ? ;";
        try(PreparedStatement statement = connection.prepareStatement(forUpdate)){
            statement.setLong(1,id);
            statement.setBigDecimal(2,amount);

            int update = statement.executeUpdate();
            if (update != 1){
                throw new DataSqlException("Не удалось обновить строку ",null);
            }

        }catch (SQLException e){
            throw new DataSqlException("Ошибка обновления строки ",e);
        }
    }

    @Override
    public void updateStatus(Connection connection, long id, AccountStatus newStatus) {
        String updateStatus = "update accounts set status = ? where id = ? ;";
        try(PreparedStatement statement = connection.prepareStatement(updateStatus)){
            statement.setString(1,String.valueOf(newStatus).trim());
            statement.setLong(2,id);

            int updateRow = statement.executeUpdate();
            if (updateRow != 1){
                throw new DataSqlException("Ошибка обновления строки ",null);
            }
        }catch (SQLException e){
            throw new DataSqlException("Ошибка обновления ",e);        }
    }

    private Account mapToAccount(ResultSet rs){
        if (rs == null){
            throw new DataSqlException("Result set is null param. ",null);
        }

        try {
            Long id = rs.getLong("id");
            Long customerId = rs.getLong("customer_id");
            String accountNumber = rs.getString("account_number");
            BigDecimal balance = rs.getBigDecimal("balance");
            String currency = rs.getString("currency").trim();
            AccountStatus status = AccountStatus.valueOf(rs.getString("status"));
            OffsetDateTime createdAt = rs.getObject("created_at", OffsetDateTime.class);

            return new Account(id,customerId,accountNumber,balance,currency,status,createdAt);

        }catch (SQLException e){
            throw new DataSqlException("Ошибка маппинга полей.",e);
        }
    }
}
