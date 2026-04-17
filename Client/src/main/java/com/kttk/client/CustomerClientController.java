package com.kttk.client;

import model.Customer;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Controller
public class CustomerClientController {

    private final RestTemplate restTemplate = new RestTemplate();
    private final String gatewayUrl = "http://localhost:8081/api/customers";

    @GetMapping({"/customers", "/"})
    public String customerList(@RequestParam(required = false) String search, Model model) {
        String url = gatewayUrl;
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
        model.addAttribute("customers", response.getBody());
        model.addAttribute("search", search == null ? "" : search);
        return "customers";
    }

    @GetMapping("/customers/{id}")
    public String customerDetail(@PathVariable String id, Model model) {
        String url = gatewayUrl + "/" + id;
        ResponseEntity<Customer> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<Customer>() {
                }
        );
        model.addAttribute("customer", response.getBody());
        return "customer-detail";
    }

    @PostMapping("/customers/{id}")
    public String updateCustomer(@PathVariable String id, @ModelAttribute Customer customer, Model model) {
        String url = gatewayUrl + "/" + id;
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Customer> request = new HttpEntity<>(customer, headers);
        restTemplate.exchange(
                url,
                HttpMethod.PUT,
                request,
                new ParameterizedTypeReference<Customer>() {
                }
        );
        return "redirect:/customers";
    }
}
