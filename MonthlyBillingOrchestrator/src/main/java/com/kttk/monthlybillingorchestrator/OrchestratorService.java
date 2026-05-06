package com.kttk.monthlybillingorchestrator;

import model.*;
import model.enums.InvoiceDetailType;
import model.enums.InvoiceStatus;
import model.enums.ServiceType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * OrchestratorService — nghiệp vụ tạo hóa đơn hàng tháng (Module 2B).
 *
 * - getDashboard()  : Gom trạng thái tất cả phòng (badge 🔴🔵🟢)
 *                     → trả về List<Invoice> với billingStatus được set
 * - preview()       : Tính toán bản nháp hóa đơn on-the-fly (chưa lưu DB)
 *                     → trả về Invoice với listInvoiceDetail + total được set
 * - generate()      : Validate + gọi BillingService lưu Invoice/InvoiceDetail + khóa UtilityReading
 *                     → nhận Invoice trực tiếp (thay GenerateRequest)
 */
@Service
public class OrchestratorService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${app.services.rental}")
    private String rentalUrl;

    @Value("${app.services.billing}")
    private String billingUrl;

    // ============================================================
    // GIAI ĐOẠN 1: DASHBOARD
    // ============================================================

    /**
     * Gom trạng thái từng phòng cho tháng/năm đã chọn.
     * Trả về List<Invoice> — mỗi Invoice đại diện cho 1 phòng:
     *   - invoice.contract.room.name     → tên phòng
     *   - invoice.contract.customer.name → tên khách thuê
     *   - invoice.billingStatus          → MISSING_READING | NO_INVOICE | HAS_INVOICE
     *   - invoice.id                     → invoiceId (null nếu chưa có HĐ)
     *   - invoice.status                 → PAID | UNPAID (null nếu chưa có HĐ)
     */
    public List<Invoice> getDashboard(int month, int year) {
        // 1. Lấy danh sách hợp đồng ACTIVE
        List<Contract> activeContracts = getActiveContracts();

        // 2. Lấy tất cả Invoice trong tháng từ BillingService
        List<Invoice> invoices = getInvoicesForMonth(month, year);
        // Map contractId -> Invoice
        Map<String, Invoice> invoiceMap = invoices.stream()
                .filter(inv -> inv.getContract() != null && inv.getContract().getId() != null)
                .collect(Collectors.toMap(
                        inv -> inv.getContract().getId(),
                        inv -> inv,
                        (a, b) -> a
                ));

        // 3. Lấy tất cả UtilityReading trong tháng từ BillingService
        List<UtilityReading> readings = getAllUtilityReadingsForMonth(month, year);
        // Map contractId -> số lượng reading
        Map<String, Long> readingCountByContract = readings.stream()
                .filter(r -> r.getContract() != null && r.getContract().getId() != null)
                .collect(Collectors.groupingBy(
                        r -> r.getContract().getId(),
                        Collectors.counting()
                ));

        // 4. Build kết quả: mỗi Contract -> 1 Invoice đại diện (có thể là Invoice rỗng)
        List<Invoice> result = new ArrayList<>();
        for (Contract contract : activeContracts) {
            String contractId = contract.getId();
            long readingCount = readingCountByContract.getOrDefault(contractId, 0L);

            Invoice entry;
            if (invoiceMap.containsKey(contractId)) {
                // Đã có hóa đơn — dùng Invoice thực từ BillingService
                entry = invoiceMap.get(contractId);
                entry.setBillingStatus("HAS_INVOICE");
                // Gắn Contract đầy đủ (có room.name, customer.name)
                entry.setContract(contract);
            } else {
                // Chưa có hóa đơn — tạo Invoice rỗng mang thông tin phòng/khách
                entry = new Invoice();
                entry.setMonth(month);
                entry.setYear(year);
                entry.setContract(contract);
                if (readingCount < 2) {
                    // Chưa chốt đủ điện + nước (cần >= 2 readings: SV001 + SV002)
                    entry.setBillingStatus("MISSING_READING");
                } else {
                    // Đủ điều kiện, chưa có hóa đơn
                    entry.setBillingStatus("NO_INVOICE");
                }
            }
            result.add(entry);
        }
        return result;
    }

    // ============================================================
    // GIAI ĐOẠN 2A: PREVIEW — tính toán bản nháp on-the-fly
    // ============================================================

    /**
     * Tính toán bản nháp hóa đơn cho contractId/month/year.
     * Không lưu DB. Trả về Invoice với:
     *   - invoice.listInvoiceDetail → danh sách các dòng chi tiết
     *   - invoice.total             → tổng tiền
     *   - invoice.contract.id       → contractId
     *   - invoice.month, invoice.year
     */
    public Invoice preview(String contractId, int month, int year) {
        Invoice draft = new Invoice();
        Contract contractRef = new Contract();
        contractRef.setId(contractId);
        draft.setContract(contractRef);
        draft.setMonth(month);
        draft.setYear(year);

        List<InvoiceDetail> details = new ArrayList<>();

        // 1. Lấy thông tin contract (priceSnapshot, room, customer)
        Contract contract = getContractById(contractId);
        if (contract == null) {
            throw new RuntimeException("Không tìm thấy hợp đồng: " + contractId);
        }

        // 2. Tiền phòng (ROOM_RENT)
        InvoiceDetail roomRent = new InvoiceDetail();
        // Dùng ContractService để mang tên phòng vào description
        ContractService roomCs = new ContractService();
        model.Service roomSvc = new model.Service();
        roomSvc.setName("Tiền phòng " +
                (contract.getRoom() != null ? contract.getRoom().getName() : contractId));
        roomCs.setService(roomSvc);
        roomRent.setContractService(roomCs);
        roomRent.setQuantity(1);
        roomRent.setUnitPrice(contract.getPriceSnapshot());
        roomRent.setAmount(contract.getPriceSnapshot());
        roomRent.setType(InvoiceDetailType.ROOM_RENT);
        details.add(roomRent);

        // 3. Lấy tất cả ContractService (FIXED + METERED)
        List<ContractService> contractServices = getAllServicesByContractId(contractId);

        // 4. Dịch vụ cố định (FIXED)
        List<ContractService> fixedServices = contractServices.stream()
                .filter(cs -> cs.getService() != null && ServiceType.FIXED.equals(cs.getService().getType()))
                .collect(Collectors.toList());
        for (ContractService cs : fixedServices) {
            InvoiceDetail d = new InvoiceDetail();
            d.setContractService(cs);
            double qty = cs.getQuantity() != null ? cs.getQuantity() : 1;
            d.setQuantity(qty);
            d.setUnitPrice(cs.getUnitPrice());
            d.setAmount(qty * cs.getUnitPrice());
            d.setType(InvoiceDetailType.ROOM_SERVICE);
            details.add(d);
        }

        // 5. Dịch vụ đo đếm (METERED) — tính từ UtilityReading
        List<ContractService> meteredServices = contractServices.stream()
                .filter(cs -> cs.getService() != null && ServiceType.METERED.equals(cs.getService().getType()))
                .collect(Collectors.toList());

        // Lấy UtilityReadings cho tháng/năm này
        List<UtilityReading> readings = getUtilityReadings(contractId, month, year);
        // Map serviceId -> UtilityReading
        Map<String, UtilityReading> readingMap = readings.stream()
                .filter(r -> r.getService() != null)
                .collect(Collectors.toMap(r -> r.getService().getId(), r -> r, (a, b) -> a));

        for (ContractService cs : meteredServices) {
            String svcId = cs.getService().getId();
            UtilityReading reading = readingMap.get(svcId);
            if (reading != null) {
                double consumed = reading.getNewIndex() - reading.getOldIndex();
                if (consumed < 0) consumed = 0;

                // Gắn tên dịch vụ + chỉ số vào ContractService.service.name
                ContractService csWithDesc = new ContractService();
                model.Service svcWithDesc = new model.Service();
                svcWithDesc.setName(cs.getService().getName()
                        + " (" + (int) reading.getOldIndex() + " → " + (int) reading.getNewIndex()
                        + " " + cs.getService().getUnit() + ")");
                csWithDesc.setService(svcWithDesc);
                csWithDesc.setUnitPrice(cs.getUnitPrice());

                InvoiceDetail d = new InvoiceDetail();
                d.setContractService(csWithDesc);
                d.setQuantity(consumed);
                d.setUnitPrice(cs.getUnitPrice());
                d.setAmount(consumed * cs.getUnitPrice());
                d.setType(InvoiceDetailType.ROOM_SERVICE);
                d.setUtilityReading(reading); // mang id của reading để lock sau
                details.add(d);
            }
        }

        draft.setListInvoiceDetail(details);
        draft.recalcTotal();
        return draft;
    }

    // ============================================================
    // GIAI ĐOẠN 3: GENERATE — Chốt & Lưu hóa đơn
    // ============================================================

    /**
     * Validate, lưu Invoice + InvoiceDetail vào BillingService, khóa UtilityReading.
     * Nhận Invoice trực tiếp (thay cho GenerateRequest DTO).
     * Trả về invoiceId vừa tạo.
     */
    public String generate(Invoice req) {
        if (req.getContract() == null || req.getContract().getId() == null
                || req.getListInvoiceDetail() == null || req.getListInvoiceDetail().isEmpty()) {
            throw new IllegalArgumentException("Dữ liệu hóa đơn không hợp lệ.");
        }

        // Build Invoice object gửi lên BillingService
        Invoice invoice = new Invoice();
        invoice.setMonth(req.getMonth());
        invoice.setYear(req.getYear());
        invoice.setCreatedDate(LocalDate.now());
        invoice.setStatus(InvoiceStatus.UNPAID);
        invoice.setNote(req.getNote() != null ? req.getNote() : "");
        invoice.setContract(req.getContract());

        List<InvoiceDetail> detailList = new ArrayList<>();
        for (InvoiceDetail d : req.getListInvoiceDetail()) {
            InvoiceDetail detail = new InvoiceDetail();
            detail.setQuantity(d.getQuantity());
            detail.setUnitPrice(d.getUnitPrice());
            detail.setAmount(d.getAmount());
            detail.setType(d.getType() != null ? d.getType() : InvoiceDetailType.ROOM_SERVICE);
            detail.setContractService(d.getContractService());
            detail.setUtilityReading(d.getUtilityReading());
            detailList.add(detail);
        }
        invoice.setListInvoiceDetail(detailList);

        // Gọi BillingService lưu Invoice
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Invoice> entity = new HttpEntity<>(invoice, headers);

        ResponseEntity<Invoice> resp = restTemplate.exchange(
                billingUrl + "/invoices",
                HttpMethod.POST,
                entity,
                Invoice.class
        );

        Invoice saved = resp.getBody();
        if (saved == null || saved.getId() == null) {
            throw new RuntimeException("BillingService không trả về invoiceId.");
        }

        // Khóa UtilityReading của tháng này (không cho sửa nữa)
        List<UtilityReading> readings = getUtilityReadings(
                req.getContract().getId(), req.getMonth(), req.getYear());
        for (UtilityReading ur : readings) {
            if (ur.getId() != null) {
                try {
                    restTemplate.put(billingUrl + "/utility-readings/" + ur.getId() + "/lock", null);
                } catch (Exception e) {
                    // Log nhưng không fail nếu lock lỗi
                    System.err.println("Không thể khóa UtilityReading " + ur.getId() + ": " + e.getMessage());
                }
            }
        }

        return saved.getId();
    }

    // ============================================================
    // HELPER — gọi các service
    // ============================================================

    private List<Contract> getActiveContracts() {
        try {
            ResponseEntity<List<Contract>> resp = restTemplate.exchange(
                    rentalUrl + "/active-contracts",
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<List<Contract>>() {}
            );
            return resp.getBody() != null ? resp.getBody() : Collections.emptyList();
        } catch (Exception e) {
            System.err.println("Lỗi gọi RentalService active-contracts: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    private Contract getContractById(String contractId) {
        try {
            ResponseEntity<Contract> resp = restTemplate.exchange(
                    rentalUrl + "/contracts/" + contractId,
                    HttpMethod.GET, null,
                    Contract.class
            );
            return resp.getBody();
        } catch (Exception e) {
            System.err.println("Lỗi gọi RentalService contract " + contractId + ": " + e.getMessage());
            return null;
        }
    }

    private List<ContractService> getAllServicesByContractId(String contractId) {
        try {
            ResponseEntity<List<ContractService>> resp = restTemplate.exchange(
                    rentalUrl + "/" + contractId + "/all-services",
                    HttpMethod.GET, null,
                    new ParameterizedTypeReference<List<ContractService>>() {}
            );
            return resp.getBody() != null ? resp.getBody() : Collections.emptyList();
        } catch (Exception e) {
            System.err.println("Lỗi gọi RentalService all-services cho " + contractId + ": " + e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<UtilityReading> getUtilityReadings(String contractId, int month, int year) {
        try {
            String url = billingUrl + "/utility-readings?contractId=" + contractId
                    + "&month=" + month + "&year=" + year;
            ResponseEntity<List<UtilityReading>> resp = restTemplate.exchange(
                    url, HttpMethod.GET, null,
                    new ParameterizedTypeReference<List<UtilityReading>>() {}
            );
            return resp.getBody() != null ? resp.getBody() : Collections.emptyList();
        } catch (Exception e) {
            System.err.println("Lỗi gọi BillingService utility-readings: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<Invoice> getInvoicesForMonth(int month, int year) {
        try {
            String url = billingUrl + "/invoices?month=" + month + "&year=" + year;
            ResponseEntity<List<Invoice>> resp = restTemplate.exchange(
                    url, HttpMethod.GET, null,
                    new ParameterizedTypeReference<List<Invoice>>() {}
            );
            return resp.getBody() != null ? resp.getBody() : Collections.emptyList();
        } catch (Exception e) {
            System.err.println("Lỗi gọi BillingService invoices: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<UtilityReading> getAllUtilityReadingsForMonth(int month, int year) {
        try {
            String url = billingUrl + "/utility-readings/all-for-month?month=" + month + "&year=" + year;
            ResponseEntity<List<UtilityReading>> resp = restTemplate.exchange(
                    url, HttpMethod.GET, null,
                    new ParameterizedTypeReference<List<UtilityReading>>() {}
            );
            return resp.getBody() != null ? resp.getBody() : Collections.emptyList();
        } catch (Exception e) {
            System.err.println("Lỗi gọi BillingService all utility-readings: " + e.getMessage());
            return Collections.emptyList();
        }
    }
}
