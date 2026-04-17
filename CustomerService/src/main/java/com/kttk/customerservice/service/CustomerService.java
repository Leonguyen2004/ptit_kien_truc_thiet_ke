package com.kttk.customerservice.service;

import com.kttk.customerservice.entity.CustomerEntity;
import com.kttk.customerservice.repository.CustomerRepository;
import model.Customer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CustomerService {

    @Autowired
    private CustomerRepository repository;

    public List<Customer> searchCustomers(String search) {
        if (search == null || search.isBlank()) {
            return repository.findAll().stream().map(this::toModel).collect(Collectors.toList());
        }
        return repository.findByNameContainingIgnoreCase(search).stream().map(this::toModel).collect(Collectors.toList());
    }

    public Customer getCustomer(String id) {
        Optional<CustomerEntity> entity = repository.findById(id);
        return entity.map(this::toModel).orElse(null);
    }

    public Customer updateCustomer(String id, Customer customer) {
        Optional<CustomerEntity> optional = repository.findById(id);
        if (optional.isEmpty()) {
            return null;
        }
        CustomerEntity entity = optional.get();
        entity.setName(customer.getName());
        entity.setDateOfBirth(customer.getDateOfBirth());
        entity.setGender(customer.getGender());
        entity.setCccd(customer.getCccd());
        entity.setPhoneNumber(customer.getPhoneNumber());
        entity.setEmail(customer.getEmail());
        entity.setAddress(customer.getAddress());
        entity.setBankAccount(customer.getBankAccount());
        entity.setBankName(customer.getBankName());
        entity.setStatus(customer.getStatus());
        repository.save(entity);
        return toModel(entity);
    }

    private Customer toModel(CustomerEntity entity) {
        Customer customer = new Customer();
        customer.setId(entity.getId());
        customer.setName(entity.getName());
        customer.setDateOfBirth(entity.getDateOfBirth());
        customer.setGender(entity.getGender());
        customer.setCccd(entity.getCccd());
        customer.setPhoneNumber(entity.getPhoneNumber());
        customer.setEmail(entity.getEmail());
        customer.setAddress(entity.getAddress());
        customer.setBankAccount(entity.getBankAccount());
        customer.setBankName(entity.getBankName());
        customer.setStatus(entity.getStatus());
        return customer;
    }
}
