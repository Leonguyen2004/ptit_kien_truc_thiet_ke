package com.kttk.client;

import model.Contract;
import model.Customer;
import model.Invoice;
import model.InvoiceDetail;
import model.Service;
import model.UtilityReading;
import model.enums.InvoiceDetailType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.format.annotation.DateTimeFormat;
import jakarta.servlet.http.HttpSession;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class ClientController {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${app.services.customer}")
    private String customerServiceUrl;

    @Value("${app.services.rental}")
    private String rentalServiceUrl;

    @Value("${app.services.billing}")
    private String billingServiceUrl;

    @Value("${app.services.orchestrator}")
    private String orchestratorUrl;

    @Value("${app.services.statistic_orchestrator}")
    private String statisticOrchestratorUrl;

    // ============================================================
    // AUTHENTICATION: LOGIN & REGISTER
    // ============================================================

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/login")
    public String login(@RequestParam String username, @RequestParam String password, HttpSession session, Model model) {
        String url = customerServiceUrl + "/auth/login";
        Map<String, String> request = new HashMap<>();
        request.put("username", username);
        request.put("password", password);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
            if (response.getStatusCode() == HttpStatus.OK) {
                session.setAttribute("user", response.getBody());
                return "redirect:/";
            }
        } catch (HttpClientErrorException e) {
            model.addAttribute("error", "Sai tên đăng nhập hoặc mật khẩu");
        }
        return "login";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username, @RequestParam String password, @RequestParam String confirmPassword, Model model) {
        String url = customerServiceUrl + "/auth/register";
        Map<String, String> request = new HashMap<>();
        request.put("username", username);
        request.put("password", password);
        request.put("confirmPassword", confirmPassword);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
            if (response.getStatusCode() == HttpStatus.OK) {
                return "redirect:/login?registered=true";
            }
        } catch (HttpClientErrorException e) {
            model.addAttribute("error", e.getResponseBodyAsString());
        }
        return "register";
    }

    // ============================================================
    // MODULE 1: CUSTOMER MANAGEMENT
    // ============================================================

    @GetMapping("/")
    public String home() {
        return "home";
    }

    @GetMapping("/customers")
    public String customerList(@RequestParam(required = false) String search, Model model) {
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
        model.addAttribute("customers", response.getBody());
        model.addAttribute("search", search == null ? "" : search);
        return "customers";
    }

    @GetMapping("/customers/{id}")
    public String customerDetail(@PathVariable String id, Model model) {
        String url = customerServiceUrl + "/" + id;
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
        String url = customerServiceUrl + "/" + id;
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

    // =========================================================
    // MODULE 2A: UTILITY READINGS (Ghi chỉ số Dịch Vụ)
    // =========================================================

    // GIAI ĐOẠN 1: Hiển thị danh sách phòng & khách thuê
    @GetMapping("/utility-readings")
    public String utilityList(@RequestParam(required = false) Integer month,
                              @RequestParam(required = false) Integer year,
                              Model model) {
        LocalDate now = LocalDate.now();
        int currentMonth = month != null ? month : now.getMonthValue();
        int currentYear = year != null ? year : now.getYear();

        // Bước 1: Lấy List<Contract> từ RentalService
        List<Contract> activeContracts = new ArrayList<>();
        try {
            ResponseEntity<List<Contract>> contractResponse = restTemplate.exchange(
                    rentalServiceUrl + "/active-contracts",
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<List<Contract>>() {}
            );
            if (contractResponse.getBody() != null) {
                activeContracts = contractResponse.getBody();
            }
        } catch (Exception e) {
            model.addAttribute("error", "Không thể kết nối RentalService: " + e.getMessage());
            model.addAttribute("contracts", new ArrayList<>());
            return "utility-list";
        }

        // Bước 2: Gộp tập customer.id, gọi CustomerService POST /customers/batch -> List<Customer>
        List<String> customerIds = activeContracts.stream()
                .filter(c -> c.getCustomer() != null && c.getCustomer().getId() != null)
                .map(c -> c.getCustomer().getId())
                .distinct()
                .collect(Collectors.toList());

        Map<String, Customer> customerMap = new HashMap<>();
        if (!customerIds.isEmpty()) {
            try {
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<List<String>> batchRequest = new HttpEntity<>(customerIds, headers);
                ResponseEntity<List<Customer>> customerResponse = restTemplate.exchange(
                        customerServiceUrl + "/batch",
                        HttpMethod.POST,
                        batchRequest,
                        new ParameterizedTypeReference<List<Customer>>() {}
                );
                if (customerResponse.getBody() != null) {
                    for (Customer c : customerResponse.getBody()) {
                        customerMap.put(c.getId(), c);
                    }
                }
            } catch (Exception e) {
                model.addAttribute("error", "Không thể kết nối CustomerService: " + e.getMessage());
            }
        }

        // Bước 3: Lấy tất cả UtilityReading của tháng/năm này để kiểm tra trạng thái nhập
        Map<String, Set<String>> recordedServiceMap = new HashMap<>(); // contractId -> Set of serviceIds
        try {
            String url = billingServiceUrl + "/utility-readings/all-for-month?month=" + currentMonth + "&year=" + currentYear;
            ResponseEntity<List<UtilityReading>> readingsResponse = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<List<UtilityReading>>() {}
            );
            if (readingsResponse.getBody() != null) {
                for (UtilityReading r : readingsResponse.getBody()) {
                    String contractId = r.getContract().getId();
                    String serviceId = r.getService().getId();
                    recordedServiceMap.computeIfAbsent(contractId, k -> new HashSet<>()).add(serviceId);
                }
            }
        } catch (Exception e) {
            model.addAttribute("warning", "Không thể lấy trạng thái nhập chỉ số: " + e.getMessage());
        }

        // Bước 4: Enrich contract.customer và xác định trạng thái
        Map<String, String> statusMap = new HashMap<>();
        for (Contract contract : activeContracts) {
            if (contract.getCustomer() != null && contract.getCustomer().getId() != null) {
                Customer fullCustomer = customerMap.get(contract.getCustomer().getId());
                if (fullCustomer != null) {
                    contract.setCustomer(fullCustomer);
                }
            }
            
            // Kiểm tra xem đã nhập đủ 2 loại dịch vụ chưa (SV001: Điện, SV002: Nước)
            Set<String> services = recordedServiceMap.getOrDefault(contract.getId(), new HashSet<>());
            boolean isCompleted = services.contains("SV001") && services.contains("SV002");
            statusMap.put(contract.getId(), isCompleted ? "COMPLETED" : "PENDING");
        }

        model.addAttribute("contracts", activeContracts);
        model.addAttribute("statusMap", statusMap);
        model.addAttribute("currentMonth", currentMonth);
        model.addAttribute("currentYear", currentYear);
        return "utility-list";
    }

    // GIAI ĐOẠN 2: Lấy dữ liệu khởi tạo form (hiển thị oldIndex)
    @GetMapping("/utility-readings/{contractId}/form")
    public String utilityForm(@PathVariable String contractId,
                              @RequestParam(required = false) Integer month,
                              @RequestParam(required = false) Integer year,
                              Model model) {
        LocalDate now = LocalDate.now();
        int currentMonth = month != null ? month : now.getMonthValue();
        int currentYear = year != null ? year : now.getYear();

        // Bước 1: Lấy List<UtilityReading> từ BillingService cho tháng/năm đang chọn
        List<UtilityReading> existingReadings = new ArrayList<>();
        try {
            String url = billingServiceUrl + "/utility-readings?contractId=" + contractId
                    + "&month=" + currentMonth + "&year=" + currentYear;
            ResponseEntity<List<UtilityReading>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<List<UtilityReading>>() {}
            );
            if (response.getBody() != null) {
                existingReadings = response.getBody();
            }
        } catch (Exception e) {
            model.addAttribute("warning", "Chưa có dữ liệu chỉ số tháng này.");
        }

        // Bước 2: Tìm bản ghi hiện tại của tháng đang chọn cho từng dịch vụ (để pre-fill form)
        UtilityReading electricCurrentReading = null;
        UtilityReading waterCurrentReading = null;
        for (UtilityReading r : existingReadings) {
            String svcId = r.getService() != null ? r.getService().getId() : "";
            if ("SV001".equals(svcId)) electricCurrentReading = r;
            if ("SV002".equals(svcId)) waterCurrentReading = r;
        }

        // Bước 3: Lấy oldIndex từ kỳ TRƯỚC (newIndex của bản ghi tháng trước)
        double electricOldIndex = 0;
        double waterOldIndex = 0;

        if (electricCurrentReading != null) {
            electricOldIndex = electricCurrentReading.getOldIndex();
        } else {
            try {
                String url = billingServiceUrl + "/utility-readings/previous?contractId=" + contractId
                        + "&serviceId=SV001&month=" + currentMonth + "&year=" + currentYear;
                ResponseEntity<UtilityReading> resp = restTemplate.exchange(
                        url, HttpMethod.GET, null, UtilityReading.class);
                if (resp.getBody() != null) {
                    electricOldIndex = resp.getBody().getNewIndex();
                }
            } catch (Exception ignored) { /* Không có kỳ trước, mặc định = 0 */ }
        }

        if (waterCurrentReading != null) {
            waterOldIndex = waterCurrentReading.getOldIndex();
        } else {
            try {
                String url = billingServiceUrl + "/utility-readings/previous?contractId=" + contractId
                        + "&serviceId=SV002&month=" + currentMonth + "&year=" + currentYear;
                ResponseEntity<UtilityReading> resp = restTemplate.exchange(
                        url, HttpMethod.GET, null, UtilityReading.class);
                if (resp.getBody() != null) {
                    waterOldIndex = resp.getBody().getNewIndex();
                }
            } catch (Exception ignored) { /* Không có kỳ trước, mặc định = 0 */ }
        }

        model.addAttribute("contractId", contractId);
        model.addAttribute("month", currentMonth);
        model.addAttribute("year", currentYear);
        model.addAttribute("electricOldIndex", electricOldIndex);
        model.addAttribute("waterOldIndex", waterOldIndex);
        model.addAttribute("electricCurrentReading", electricCurrentReading);
        model.addAttribute("waterCurrentReading", waterCurrentReading);
        model.addAttribute("existingReadings", existingReadings);
        return "utility-form";
    }

    // GIAI ĐOẠN 3: Nhập, Validate và Lưu chỉ số (Upsert)
    @PostMapping("/utility-readings/{contractId}/save")
    public String saveUtilityReading(@PathVariable String contractId,
                                     @RequestParam String serviceId,
                                     @RequestParam int month,
                                     @RequestParam int year,
                                     @RequestParam double oldIndex,
                                     @RequestParam double newIndex,
                                     @RequestParam(required = false) MultipartFile imageFile,
                                     @RequestParam(required = false, defaultValue = "") String amountProofUrl) {
        
        String finalImageUrl = amountProofUrl;

        // Xử lý upload file nếu có
        if (imageFile != null && !imageFile.isEmpty()) {
            try {
                // Lưu vào thư mục uploads trong project root của Client
                String uploadDir = "Client/uploads/";
                File dir = new File(uploadDir);
                if (!dir.exists()) dir.mkdirs();

                String fileName = System.currentTimeMillis() + "_" + imageFile.getOriginalFilename();
                Path filePath = Paths.get(uploadDir + fileName);
                Files.copy(imageFile.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
                
                // URL sẽ được serve qua /uploads/**
                finalImageUrl = "/uploads/" + fileName;
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        // Build model.UtilityReading để gửi tới BillingService
        Contract contract = new Contract();
        contract.setId(contractId);

        Service service = new Service();
        service.setId(serviceId);

        UtilityReading reading = new UtilityReading();
        reading.setContract(contract);
        reading.setService(service);
        reading.setMonth(month);
        reading.setYear(year);
        reading.setOldIndex(oldIndex);
        reading.setNewIndex(newIndex);
        reading.setAmountProofUrl(finalImageUrl);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<UtilityReading> request = new HttpEntity<>(reading, headers);

        try {
            restTemplate.exchange(
                    billingServiceUrl + "/utility-readings",
                    HttpMethod.POST,
                    request,
                    UtilityReading.class
            );
            return "redirect:/utility-readings/" + contractId + "/form?month=" + month + "&year=" + year + "&saved=true";
        } catch (HttpClientErrorException.BadRequest e) {
            return "redirect:/utility-readings/" + contractId + "/form?month=" + month + "&year=" + year
                    + "&error=" + java.net.URLEncoder.encode(
                            e.getResponseBodyAsString(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "redirect:/utility-readings/" + contractId + "/form?month=" + month + "&year=" + year
                    + "&error=Lỗi+hệ+thống";
        }
    }

    // ============================================================
    // MODULE 2B: BILLING (Quản lý & Tạo Hóa đơn Hàng Tháng)
    // ============================================================

    // GIAI ĐOẠN 1: Dashboard — bảng điều khiển hóa đơn
    @GetMapping("/billings/dashboard")
    public String dashboard(
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            Model model) {

        LocalDate now = LocalDate.now();
        int m = month != null ? month : now.getMonthValue();
        int y = year != null ? year : now.getYear();

        // Orchestrator trả về List<Invoice> — invoice.billingStatus mang trạng thái phòng
        List<Invoice> rooms = new ArrayList<>();
        try {
            String url = orchestratorUrl + "/dashboard?month=" + m + "&year=" + y;
            ResponseEntity<List<Invoice>> resp = restTemplate.exchange(
                    url, HttpMethod.GET, null,
                    new ParameterizedTypeReference<List<Invoice>>() {}
            );
            if (resp.getBody() != null) rooms = resp.getBody();
        } catch (Exception e) {
            model.addAttribute("error", "Không thể kết nối Orchestrator: " + e.getMessage());
        }

        model.addAttribute("rooms", rooms);
        model.addAttribute("month", m);
        model.addAttribute("year", y);
        model.addAttribute("currentYear", now.getYear());
        return "billing-dashboard";
    }

    // GIAI ĐOẠN 2A: Preview — auto-preview bản nháp
    @GetMapping("/billings/preview/{contractId}")
    public String preview(
            @PathVariable String contractId,
            @RequestParam int month,
            @RequestParam int year,
            Model model) {

        // Orchestrator trả về Invoice với listInvoiceDetail + total được set
        Invoice draft = null;
        String errorMsg = null;
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("contractId", contractId);
            body.put("month", month);
            body.put("year", year);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> req = new HttpEntity<>(body, headers);

            ResponseEntity<Invoice> resp = restTemplate.exchange(
                    orchestratorUrl + "/preview",
                    HttpMethod.POST, req,
                    Invoice.class
            );
            draft = resp.getBody();
        } catch (Exception e) {
            errorMsg = "Lỗi khi xem trước hóa đơn: " + e.getMessage();
        }

        model.addAttribute("draft", draft);
        model.addAttribute("contractId", contractId);
        model.addAttribute("month", month);
        model.addAttribute("year", year);
        model.addAttribute("error", errorMsg);
        return "billing-preview";
    }

    // GIAI ĐOẠN 2B: Xem hóa đơn đã chốt (read-only)
    @GetMapping("/billings/invoices/{invoiceId}")
    public String viewInvoice(
            @PathVariable String invoiceId,
            @RequestParam(required = false) String saved,
            Model model) {

        Invoice invoice = null;
        String errorMsg = null;
        try {
            ResponseEntity<Invoice> resp = restTemplate.exchange(
                    billingServiceUrl + "/invoices/" + invoiceId,
                    HttpMethod.GET, null,
                    Invoice.class
            );
            invoice = resp.getBody();

            // Enrich Contract (Room) and Customer info
            if (invoice != null && invoice.getContract() != null && invoice.getContract().getId() != null) {
                try {
                    ResponseEntity<model.Contract> contractResp = restTemplate.exchange(
                            rentalServiceUrl + "/contracts/" + invoice.getContract().getId(),
                            HttpMethod.GET, null,
                            model.Contract.class
                    );
                    model.Contract contract = contractResp.getBody();
                    if (contract != null) {
                        invoice.setContract(contract);
                        if (contract.getCustomer() != null && contract.getCustomer().getId() != null) {
                            try {
                                ResponseEntity<model.Customer> customerResp = restTemplate.exchange(
                                        customerServiceUrl + "/" + contract.getCustomer().getId(),
                                        HttpMethod.GET, null,
                                        model.Customer.class
                                );
                                contract.setCustomer(customerResp.getBody());
                            } catch (Exception ignored) {}
                        }
                    }
                } catch (Exception ignored) {}
            }

        } catch (Exception e) {
            errorMsg = "Không tìm thấy hóa đơn: " + e.getMessage();
        }

        model.addAttribute("invoice", invoice);
        model.addAttribute("error", errorMsg);
        model.addAttribute("saved", saved);
        return "billing-invoice";
    }

    // GIAI ĐOẠN 3: Chốt hóa đơn (Generate)
    @PostMapping("/billings/generate")
    public String generate(
            @RequestParam String contractId,
            @RequestParam int month,
            @RequestParam int year,
            @RequestParam(required = false, defaultValue = "") String note,
            @RequestParam(required = false) List<String> desc,
            @RequestParam(required = false) List<Double> qty,
            @RequestParam(required = false) List<Double> price,
            @RequestParam(required = false) List<Double> amount,
            @RequestParam(required = false) List<String> type,
            @RequestParam(required = false) List<String> readingId,
            Model model) {

        try {
            // Build Invoice để gửi tới Orchestrator /generate
            List<InvoiceDetail> details = new ArrayList<>();
            int size = desc != null ? desc.size() : 0;
            for (int i = 0; i < size; i++) {
                InvoiceDetail d = new InvoiceDetail();
                // Dùng ContractService.service.name để mang description
                model.ContractService cs = new model.ContractService();
                model.Service svc = new model.Service();
                svc.setName(desc.get(i));
                cs.setService(svc);
                d.setContractService(cs);

                d.setQuantity(qty != null && i < qty.size() ? qty.get(i) : 1);
                d.setUnitPrice(price != null && i < price.size() ? price.get(i) : 0);
                d.setAmount(amount != null && i < amount.size() ? amount.get(i) : 0);

                String typeStr = type != null && i < type.size() ? type.get(i) : "ROOM_SERVICE";
                d.setType(InvoiceDetailType.valueOf(typeStr));

                // Nếu có readingId — gắn vào UtilityReading
                String rid = readingId != null && i < readingId.size() ? readingId.get(i) : null;
                if (rid != null && !rid.isBlank()) {
                    UtilityReading ur = new UtilityReading();
                    ur.setId(rid);
                    d.setUtilityReading(ur);
                }
                details.add(d);
            }

            // Build Invoice request
            Contract contract = new Contract();
            contract.setId(contractId);

            Invoice invoiceReq = new Invoice();
            invoiceReq.setContract(contract);
            invoiceReq.setMonth(month);
            invoiceReq.setYear(year);
            invoiceReq.setNote(note);
            invoiceReq.setListInvoiceDetail(details);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Invoice> req = new HttpEntity<>(invoiceReq, headers);

            ResponseEntity<Map> resp = restTemplate.exchange(
                    orchestratorUrl + "/generate",
                    HttpMethod.POST, req,
                    Map.class
            );

            String invoiceId = (String) (resp.getBody() != null ? resp.getBody().get("invoiceId") : null);
            if (invoiceId != null) {
                return "redirect:/billings/invoices/" + invoiceId + "?saved=true";
            } else {
                return "redirect:/billings/dashboard?month=" + month + "&year=" + year + "&error=Lỗi+chốt+hóa+đơn";
            }
        } catch (Exception e) {
            return "redirect:/billings/preview/" + contractId + "?month=" + month + "&year=" + year
                    + "&error=" + java.net.URLEncoder.encode(e.getMessage(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    // Cập nhật trạng thái thanh toán
    @PostMapping("/billings/invoices/{invoiceId}/payment")
    public String updatePayment(
            @PathVariable String invoiceId,
            @RequestParam String status) {
        try {
            Map<String, String> body = Map.of("status", status);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, String>> req = new HttpEntity<>(body, headers);
            restTemplate.exchange(
                    billingServiceUrl + "/invoices/" + invoiceId + "/payment",
                    HttpMethod.PUT, req,
                    Map.class
            );
        } catch (Exception e) {
            return "redirect:/billings/invoices/" + invoiceId + "?error=Lỗi+cập+nhật+thanh+toán";
        }
        return "redirect:/billings/invoices/" + invoiceId + "?saved=true";
    }

    // ============================================================
    // MODULE 3: REVENUE STATISTICS
    // ============================================================

    @GetMapping("/statistics/revenue")
    public String revenueStatistics(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Model model) {

        LocalDate now = LocalDate.now();
        if (startDate == null) {
            startDate = now.withDayOfMonth(1);
        }
        if (endDate == null) {
            endDate = now.withDayOfMonth(now.lengthOfMonth());
        }

        List<Map<String, Object>> statistics = new ArrayList<>();
        String errorMsg = null;

        try {
            String url = statisticOrchestratorUrl + "/revenue?startDate=" + startDate + "&endDate=" + endDate;
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    null,
                    new ParameterizedTypeReference<List<Map<String, Object>>>() {}
            );
            if (response.getBody() != null) {
                statistics = response.getBody();
            }
        } catch (Exception e) {
            errorMsg = "Không thể lấy thống kê doanh thu: " + e.getMessage();
        }

        model.addAttribute("statistics", statistics);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("error", errorMsg);

        return "revenue-statistics";
    }
}
