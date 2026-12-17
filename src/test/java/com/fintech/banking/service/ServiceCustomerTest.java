package com.fintech.banking.service;

import com.fintech.banking.exception.BankingBusinessException;
import com.fintech.banking.exception.EntityNotFoundException;
import com.fintech.banking.model.Customer;
import com.fintech.banking.repository.jdbc.JDBCCustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ServiceCustomerTest {


    @Mock
    private JDBCCustomerRepository customerRepository;

    @InjectMocks
    private ServiceCustomer serviceCustomer;

    @Test
    void shouldThrowExceptionWhenCustomerNameIsBlank() {
        assertThrows(BankingBusinessException.class,
                () -> serviceCustomer.registerClient("   ", "ivan@test.ru"));

        verifyNoInteractions(customerRepository);
    }

    @Test
    void shouldThrowExceptionWhenCustomerEmailIsInvalid() {
        assertThrows(BankingBusinessException.class,
                () -> serviceCustomer.registerClient("Иван Иванов", "invalid-email"));

        verifyNoInteractions(customerRepository);
    }

    @Test
    void shouldThrowExceptionWhenEmailAlreadyExists() {
        Customer existing = new Customer(1L, "Иван", "ivan@test.ru", OffsetDateTime.now());
        when(customerRepository.findByEmail("ivan@test.ru")).thenReturn(Optional.of(existing));

        assertThrows(BankingBusinessException.class,
                () -> serviceCustomer.registerClient("Петр Петров", "ivan@test.ru"));

        verify(customerRepository, never()).save(any());
    }

    @Test
    void shouldThrowExceptionWhenCustomerNotFoundById() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> serviceCustomer.getById(99L));
    }
}
