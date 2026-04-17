package com.kttk.customerservice;

import com.kttk.customerservice.entity.CustomerEntity;
import com.kttk.customerservice.repository.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;

@Configuration
public class DatabaseInitializer {

    @Bean
    public CommandLineRunner initDatabase(CustomerRepository repository) {
        return args -> {
            repository.save(new CustomerEntity("C001", "Nguyen Van A", LocalDate.of(1990, 4, 1), "Nam", "123456789", "0987654321", "a@example.com", "Hanoi", "123456789", "Vietcombank", "Active"));
            repository.save(new CustomerEntity("C002", "Tran Thi B", LocalDate.of(1992, 7, 15), "Nu", "987654321", "0912345678", "b@example.com", "Danang", "987654321", "Techcombank", "Active"));
            repository.save(new CustomerEntity("C003", "Le Van C", LocalDate.of(1985, 11, 22), "Nam", "456789123", "0901234567", "c@example.com", "HCMC", "456789123", "BIDV", "Inactive"));
        };
    }
}
