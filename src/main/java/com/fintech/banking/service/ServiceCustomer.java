package com.fintech.banking.service;

import com.fintech.banking.exception.BankingBusinessException;
import com.fintech.banking.exception.EntityNotFoundException;
import com.fintech.banking.model.Customer;
import com.fintech.banking.repository.jdbc.JDBCCustomerRepository;

public class ServiceCustomer {
    private final JDBCCustomerRepository repository;

    public ServiceCustomer(JDBCCustomerRepository repository) {
        this.repository = repository;
    }

    public Customer registerClient(String fullName,String email){

        if(fullName == null ||fullName.isBlank()){
            throw new BankingBusinessException("Передано некорректное имя.");
        }
        if (email == null || email.isBlank() || !email.matches("^[a-zA-Z0-9-._]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")){
            throw new BankingBusinessException("Невалидный параметр email");
        }

        if (repository.findByEmail(email.toLowerCase().trim()).isPresent()){
            throw new BankingBusinessException("Email уже используется.");
        }

        return repository.save(new Customer(null, fullName.trim(), email, null));
    }

    public Customer getById(long id){
        return repository.findById(id).orElseThrow(()->new EntityNotFoundException("Клиента с таким id нет в базе."));
    }

    public Customer findByEmail(String email){
        return repository.findByEmail(email).orElseThrow(()->new EntityNotFoundException("Клиента с таким email нет в базе."));
    }
}
