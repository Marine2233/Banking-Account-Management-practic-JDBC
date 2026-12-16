package com.fintech.banking.repository.jdbc;

import com.fintech.banking.exception.DataSqlException;
import com.fintech.banking.model.Customer;
import com.fintech.banking.repository.CustomerRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;

public class JDBCCustomerRepository implements CustomerRepository {
    private final DataSource dataSource;

    public JDBCCustomerRepository(DataSource dataSource) {
        if (dataSource == null) {
            throw new RuntimeException("data source is null.");
        }
        this.dataSource = dataSource;
    }

    @Override
    public Customer save(Customer customer) {
        String sqlQuery = "insert into customers(full_name,email) values(?,?) returning *;";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sqlQuery)) {
            ps.setString(1, customer.fullName());
            ps.setString(2, customer.email());

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                } else {
                    throw new DataSqlException("Не удалось сохранить клиента", null);
                }
            }

        } catch (SQLException e) {
            throw new DataSqlException("Ошибка сохранения клиента", e);
        }
    }

    @Override
    public Optional<Customer> findById(long id) {
        String select = "Select * from customers where id = ?;";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(select)) {
            ps.setLong(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }

        } catch (SQLException e) {
            throw new DataSqlException("Ошибка поиска по id ", e);
        }
    }

    @Override
    public Optional<Customer> findByEmail(String email) {
        String findAll = "Select * from customers  where email = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(findAll)) {
            statement.setString(1,email);

            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataSqlException("Ошибка поиска по email", e);
        }
    }

    private Customer mapRow(ResultSet rs) throws SQLException {
        return new Customer(
                rs.getLong("id"),
                rs.getString("full_name"),
                rs.getString("email"),
                rs.getObject("created_at", OffsetDateTime.class)
        );
    }
}
