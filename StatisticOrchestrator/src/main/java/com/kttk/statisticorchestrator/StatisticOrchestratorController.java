package com.kttk.statisticorchestrator;

import model.Customer;
import model.CustomerStat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/statistics")
public class StatisticOrchestratorController {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${app.services.customer}")
    private String customerServiceUrl;

    @Value("${app.services.rental}")
    private String rentalServiceUrl;

    @Value("${app.services.billing}")
    private String billingServiceUrl;

    @GetMapping("/revenue")
    public List<CustomerStat> getRevenueStatistics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        // 1. Get revenue summary from BillingService
        String billingUrl = billingServiceUrl + "/revenue-summary?startDate=" + startDate + "&endDate=" + endDate;
        ResponseEntity<List<Map<String, Object>>> billingResponse = restTemplate.exchange(
                billingUrl,
                HttpMethod.GET,
                null,
                new ParameterizedTypeReference<List<Map<String, Object>>>() {}
        );
        List<Map<String, Object>> revenueSummary = billingResponse.getBody();
        if (revenueSummary == null || revenueSummary.isEmpty()) {
            return Collections.emptyList();
        }

        // 2. Extract contractIds and map to customerIds via RentalService
        List<String> contractIds = revenueSummary.stream()
                .map(map -> (String) map.get("contractId"))
                .distinct()
                .collect(Collectors.toList());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<List<String>> reqRental = new HttpEntity<>(contractIds, headers);

        ResponseEntity<Map<String, String>> rentalResponse = restTemplate.exchange(
                rentalServiceUrl + "/contracts/batch-customers",
                HttpMethod.POST,
                reqRental,
                new ParameterizedTypeReference<Map<String, String>>() {}
        );
        Map<String, String> contractToCustomerMap = rentalResponse.getBody();
        if (contractToCustomerMap == null) {
            contractToCustomerMap = new HashMap<>();
        }

        // 3. Extract distinct customerIds and fetch Customers from CustomerService
        List<String> customerIds = contractToCustomerMap.values().stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<String, Customer> customerMap = new HashMap<>();
        if (!customerIds.isEmpty()) {
            HttpEntity<List<String>> reqCustomer = new HttpEntity<>(customerIds, headers);
            ResponseEntity<List<Customer>> customerResponse = restTemplate.exchange(
                    customerServiceUrl + "/batch",
                    HttpMethod.POST,
                    reqCustomer,
                    new ParameterizedTypeReference<List<Customer>>() {}
            );
            List<Customer> customers = customerResponse.getBody();
            if (customers != null) {
                for (Customer c : customers) {
                    customerMap.put(c.getId(), c);
                }
            }
        }

        // 4. Group by customerId and create CustomerStat
        // Temporary holding map for grouped values
        Map<String, Double> totalRevenueByCustomer = new HashMap<>();
        Map<String, Integer> totalInvoicesByCustomer = new HashMap<>();

        for (Map<String, Object> stat : revenueSummary) {
            String contractId = (String) stat.get("contractId");
            double totalRevenue = stat.get("totalRevenue") instanceof Number ? ((Number) stat.get("totalRevenue")).doubleValue() : 0.0;
            int totalInvoicesPaid = stat.get("totalInvoicesPaid") instanceof Number ? ((Number) stat.get("totalInvoicesPaid")).intValue() : 0;

            String customerId = contractToCustomerMap.get(contractId);
            if (customerId != null && customerMap.containsKey(customerId)) {
                totalRevenueByCustomer.put(customerId, totalRevenueByCustomer.getOrDefault(customerId, 0.0) + totalRevenue);
                totalInvoicesByCustomer.put(customerId, totalInvoicesByCustomer.getOrDefault(customerId, 0) + totalInvoicesPaid);
            }
        }

        List<CustomerStat> result = new ArrayList<>();
        for (String customerId : totalRevenueByCustomer.keySet()) {
            Customer c = customerMap.get(customerId);
            CustomerStat stat = new CustomerStat(c);
            stat.setTotalRevenue(totalRevenueByCustomer.get(customerId));
            stat.setTotalInvoicesPaid(totalInvoicesByCustomer.get(customerId));
            result.add(stat);
        }

        // 5. Sort by totalRevenue descending
        result.sort((s1, s2) -> Double.compare(s2.getTotalRevenue(), s1.getTotalRevenue()));

        return result;
    }
}
