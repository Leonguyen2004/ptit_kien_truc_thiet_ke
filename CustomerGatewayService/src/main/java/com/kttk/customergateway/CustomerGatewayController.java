package com.kttk.customergateway;

import model.Customer;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class CustomerGatewayController {

    private final RestTemplate restTemplate = new RestTemplate();
    private final String customerServiceUrl = "http://localhost:8082/customers";

    @GetMapping
    public List<Customer> searchCustomers(@RequestParam(required = false) String search) {
        String url = customerServiceUrl;
        if (search != null && !search.isBlank()) {
            url += "?search=" + search;
        }
        ResponseEntity<List<Customer>> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<Customer>>() {
                }
        );
        return response.getBody();
    }

    @GetMapping("/{id}")
    public Customer getCustomer(@PathVariable String id) {
        String url = customerServiceUrl + "/" + id;
        ResponseEntity<Customer> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<Customer>() {
                }
        );
        return response.getBody();
    }

    @PutMapping("/{id}")
    public Customer updateCustomer(@PathVariable String id, @RequestBody Customer customer) {
        String url = customerServiceUrl + "/" + id;
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Customer> request = new HttpEntity<>(customer, headers);
        ResponseEntity<Customer> response = restTemplate.exchange(
                url,
                HttpMethod.PUT,
                request,
                new ParameterizedTypeReference<Customer>() {
                }
        );
        return response.getBody();
    }
}
