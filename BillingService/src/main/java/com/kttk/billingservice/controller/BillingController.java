package com.kttk.billingservice.controller;

import com.kttk.billingservice.dao.BillingDAO;
import model.Invoice;
import model.UtilityReading;
import model.enums.InvoiceStatus;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * BillingController — cung cấp API cho Module 2A và Module 2B.
 *
 * === Module 2A: Chỉ số điện/nước ===
 * GET  /billings/utility-readings?contractId&month&year       -> List<UtilityReading>
 * GET  /billings/utility-readings/for-service                 -> UtilityReading
 * GET  /billings/utility-readings/previous                    -> UtilityReading
 * POST /billings/utility-readings                             -> UtilityReading
 * GET  /billings/utility-readings/all-for-month?month&year    -> List<UtilityReading>  [Module 2B]
 * PUT  /billings/utility-readings/{id}/lock                   -> 200 OK               [Module 2B]
 *
 * === Module 2B: Hóa đơn ===
 * GET  /billings/invoices?month&year          -> List<Invoice>
 * GET  /billings/invoices/{invoiceId}         -> Invoice (kèm InvoiceDetail)
 * POST /billings/invoices                     -> Invoice (201 Created)
 * PUT  /billings/invoices/{invoiceId}/payment -> 200 OK
 */
@RestController
@RequestMapping("/billings")
public class BillingController {

    private final BillingDAO billingDAO = new BillingDAO();

    // ============================================================
    // MODULE 2A — Chỉ số điện/nước
    // ============================================================

    @GetMapping("/utility-readings")
    public ResponseEntity<List<UtilityReading>> getUtilityReadings(
            @RequestParam String contractId,
            @RequestParam int month,
            @RequestParam int year) {
        List<UtilityReading> readings = billingDAO.getUtilityReadings(contractId, month, year);
        return ResponseEntity.ok(readings);
    }

    @GetMapping("/utility-readings/for-service")
    public ResponseEntity<UtilityReading> getReadingForService(
            @RequestParam String contractId,
            @RequestParam String serviceId,
            @RequestParam int month,
            @RequestParam int year) {
        UtilityReading reading = billingDAO.getReadingForService(contractId, serviceId, month, year);
        if (reading == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(reading);
    }

    @GetMapping("/utility-readings/previous")
    public ResponseEntity<UtilityReading> getPreviousReading(
            @RequestParam String contractId,
            @RequestParam String serviceId,
            @RequestParam int month,
            @RequestParam int year) {
        UtilityReading reading = billingDAO.getPreviousMonthReading(contractId, serviceId, month, year);
        if (reading == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(reading);
    }

    @PostMapping("/utility-readings")
    public ResponseEntity<?> saveUtilityReading(@RequestBody UtilityReading reading) {
        try {
            Object[] result = billingDAO.upsertUtilityReading(reading);
            String action = (String) result[0];
            UtilityReading saved = (UtilityReading) result[1];
            if ("created".equals(action)) return ResponseEntity.status(HttpStatus.CREATED).body(saved);
            else if ("updated".equals(action)) return ResponseEntity.ok(saved);
            else return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Lỗi khi lưu chỉ số.");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    /**
     * Lấy tất cả UtilityReading trong tháng/năm — dùng cho Dashboard (Module 2B).
     */
    @GetMapping("/utility-readings/all-for-month")
    public ResponseEntity<List<UtilityReading>> getAllReadingsForMonth(
            @RequestParam int month,
            @RequestParam int year) {
        List<UtilityReading> readings = billingDAO.getAllUtilityReadingsForMonth(month, year);
        return ResponseEntity.ok(readings);
    }

    /**
     * Khóa 1 bản ghi UtilityReading sau khi chốt hóa đơn (Module 2B).
     */
    @PutMapping("/utility-readings/{id}/lock")
    public ResponseEntity<?> lockUtilityReading(@PathVariable String id) {
        boolean ok = billingDAO.lockUtilityReading(id);
        if (ok) return ResponseEntity.ok(Map.of("locked", true));
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Không tìm thấy bản ghi: " + id);
    }

    // ============================================================
    // MODULE 2B — Hóa đơn
    // ============================================================

    /**
     * Lấy danh sách Invoice trong tháng/năm (dùng cho Dashboard).
     */
    @GetMapping("/invoices")
    public ResponseEntity<List<Invoice>> getInvoicesByMonth(
            @RequestParam int month,
            @RequestParam int year) {
        List<Invoice> invoices = billingDAO.getInvoicesByMonth(month, year);
        return ResponseEntity.ok(invoices);
    }

    /**
     * Lấy chi tiết 1 Invoice theo invoiceId (kèm InvoiceDetail).
     */
    @GetMapping("/invoices/{invoiceId}")
    public ResponseEntity<Invoice> getInvoiceById(@PathVariable String invoiceId) {
        Invoice invoice = billingDAO.getInvoiceById(invoiceId);
        if (invoice == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(invoice);
    }

    /**
     * Tạo mới Invoice + InvoiceDetail (Giai đoạn 3 — gọi từ Orchestrator).
     * Body: Invoice object với contract.id, month, year, status, listInvoiceDetail
     */
    @PostMapping("/invoices")
    public ResponseEntity<?> createInvoice(@RequestBody Invoice invoice) {
        try {
            // Dùng saveInvoiceRaw với descriptions được lấy từ contractService.service.name của từng detail
            List<String> descriptions = new java.util.ArrayList<>();
            if (invoice.getListInvoiceDetail() != null) {
                for (model.InvoiceDetail d : invoice.getListInvoiceDetail()) {
                    String desc = "";
                    if (d.getContractService() != null && d.getContractService().getService() != null) {
                        desc = d.getContractService().getService().getName();
                    }
                    descriptions.add(desc);
                }
            }
            Invoice saved = billingDAO.saveInvoiceRaw(invoice, descriptions);
            if (saved == null) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Lỗi lưu hóa đơn.");
            }
            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    /**
     * Cập nhật trạng thái thanh toán (PAID/UNPAID).
     * Body: { "status": "PAID" }
     */
    @PutMapping("/invoices/{invoiceId}/payment")
    public ResponseEntity<?> updatePayment(
            @PathVariable String invoiceId,
            @RequestBody Map<String, String> body) {
        String statusStr = body.get("status");
        if (statusStr == null || statusStr.isBlank()) {
            return ResponseEntity.badRequest().body("Thiếu trường 'status'.");
        }
        try {
            InvoiceStatus status = InvoiceStatus.valueOf(statusStr.toUpperCase());
            boolean ok = billingDAO.updateInvoiceStatus(invoiceId, status);
            if (ok) return ResponseEntity.ok(Map.of("updated", true));
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Không tìm thấy hóa đơn: " + invoiceId);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Trạng thái không hợp lệ: " + statusStr);
        }
    }

    /**
     * Module 3: Thống kê doanh thu theo khách hàng.
     * GET /billings/revenue-summary?startDate=2026-04-01&endDate=2026-04-30
     */
    @GetMapping("/revenue-summary")
    public ResponseEntity<List<Map<String, Object>>> getRevenueSummary(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        List<Map<String, Object>> summary = billingDAO.getRevenueSummary(startDate, endDate);
        return ResponseEntity.ok(summary);
    }
}
