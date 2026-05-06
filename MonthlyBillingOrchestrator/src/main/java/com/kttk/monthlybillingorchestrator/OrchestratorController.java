package com.kttk.monthlybillingorchestrator;

import model.Invoice;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * OrchestratorController — REST API điều phối tạo hóa đơn hàng tháng (Module 2B).
 *
 * GET  /orchestrator/dashboard?month=&year=  → List<Invoice> (invoice.billingStatus = MISSING_READING|NO_INVOICE|HAS_INVOICE)
 * POST /orchestrator/preview                 → Invoice (với listInvoiceDetail + total)
 * POST /orchestrator/generate                → {invoiceId}
 */
@RestController
@RequestMapping("/orchestrator")
public class OrchestratorController {

    private final OrchestratorService orchestratorService;

    public OrchestratorController(OrchestratorService orchestratorService) {
        this.orchestratorService = orchestratorService;
    }

    /**
     * Giai đoạn 1: Dashboard — gom trạng thái từng phòng trong tháng/năm.
     * Trả về List<Invoice> với invoice.billingStatus được set.
     */
    @GetMapping("/dashboard")
    public ResponseEntity<List<Invoice>> getDashboard(
            @RequestParam int month,
            @RequestParam int year) {
        List<Invoice> result = orchestratorService.getDashboard(month, year);
        return ResponseEntity.ok(result);
    }

    /**
     * Giai đoạn 2A: Preview — tính toán bản nháp hóa đơn on-the-fly (không lưu DB).
     * Body: { "contractId": "CT001", "month": 4, "year": 2026 }
     * Trả về Invoice với listInvoiceDetail + total đã được set.
     */
    @PostMapping("/preview")
    public ResponseEntity<?> preview(@RequestBody Map<String, Object> body) {
        String contractId = (String) body.get("contractId");
        int month = (int) body.get("month");
        int year = (int) body.get("year");

        try {
            Invoice draft = orchestratorService.preview(contractId, month, year);
            return ResponseEntity.ok(draft);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /**
     * Giai đoạn 3: Generate — chốt hóa đơn, lưu DB, khóa UtilityReading.
     * Body: Invoice { contract.id, month, year, note?, listInvoiceDetail[] }
     */
    @PostMapping("/generate")
    public ResponseEntity<?> generate(@RequestBody Invoice req) {
        try {
            String invoiceId = orchestratorService.generate(req);
            return ResponseEntity.ok(Map.of("invoiceId", invoiceId));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (RuntimeException e) {
            return ResponseEntity.internalServerError().body(e.getMessage());
        }
    }
}
