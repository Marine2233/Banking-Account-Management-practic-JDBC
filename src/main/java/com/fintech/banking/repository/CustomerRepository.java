package com.fintech.banking.repository;

import com.fintech.banking.model.Customer;

import java.util.Optional;

public interface CustomerRepository {
    Customer save(Customer customer);
    Optional<Customer> findById(long id);
    Optional<Customer> findByEmail(String email);

}
