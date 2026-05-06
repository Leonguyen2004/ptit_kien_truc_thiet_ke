package com.kttk.customerservice.controller;

import com.kttk.customerservice.dao.CustomerDAO;
import model.Customer;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/customers")
public class CustomerController {

    private final CustomerDAO customerDAO = new CustomerDAO();

    @GetMapping
    public List<Customer> searchCustomers(@RequestParam(required = false) String search) {
        return customerDAO.searchCustomer(search);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Customer> getCustomer(@PathVariable String id) {
        Customer customer = customerDAO.getCustomerById(id);
        if (customer == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(customer);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Customer> updateCustomer(@PathVariable String id, @RequestBody Customer customer) {
        Customer updated = customerDAO.updateCustomer(id, customer);
        if (updated == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(updated);
    }

    // Giai đoạn 1 - Module 2A: Lấy batch khách hàng theo danh sách ID
    @PostMapping("/batch")
    public List<Customer> getCustomersByIds(@RequestBody List<String> ids) {
        return customerDAO.getCustomersByIds(ids);
    }
}
