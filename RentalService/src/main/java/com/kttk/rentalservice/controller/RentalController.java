package com.kttk.rentalservice.controller;

import com.kttk.rentalservice.dao.RentalDAO;
import model.Contract;
import model.ContractService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
/**
 * RentalController — cung cấp API cho Module 2A và Module 2B.
 *
 * GET  /rentals/active-contracts                -> List<Contract>
 * POST /rentals/customers-by-contracts          -> List<Contract>
 * GET  /rentals/{contractId}/metered-services   -> List<ContractService>  [Module 2A]
 * GET  /rentals/contracts/{contractId}          -> Contract (priceSnapshot đầy đủ) [Module 2B]
 * GET  /rentals/{contractId}/all-services       -> List<ContractService> (FIXED+METERED) [Module 2B]
 */
@RestController
@RequestMapping("/rentals")
public class RentalController {

    private final RentalDAO rentalDAO = new RentalDAO();

    // Giai đoạn 1: Lấy danh sách hợp đồng ACTIVE (kèm room và customerId)
    @GetMapping("/active-contracts")
    public List<Contract> getActiveContracts() {
        return rentalDAO.getActiveContracts();
    }

    // Hỗ trợ BFF: Tra cứu contract (kèm customerId) từ danh sách contractId
    @PostMapping("/customers-by-contracts")
    public List<Contract> getContractsByIds(@RequestBody List<String> contractIds) {
        return rentalDAO.getContractsByIds(contractIds);
    }

    // Giai đoạn 2: Lấy chi tiết dịch vụ đo đếm (Điện/Nước) của 1 hợp đồng
    @GetMapping("/{contractId}/metered-services")
    public List<ContractService> getMeteredServices(@PathVariable String contractId) {
        return rentalDAO.getMeteredServicesByContractId(contractId);
    }

    /**
     * Module 2B: Lấy chi tiết 1 hợp đồng theo ID (kèm priceSnapshot, room, customerId).
     */
    @GetMapping("/contracts/{contractId}")
    public Contract getContractById(@PathVariable String contractId) {
        return rentalDAO.getContractById(contractId);
    }

    /**
     * Module 2B: Lấy tất cả ContractService (FIXED + METERED) của 1 hợp đồng.
     */
    @GetMapping("/{contractId}/all-services")
    public List<ContractService> getAllServices(@PathVariable String contractId) {
        return rentalDAO.getAllServicesByContractId(contractId);
    }

    /**
     * Module 3: Lấy mapping contractId -> customerId để phục vụ thống kê.
     */
    @PostMapping("/contracts/batch-customers")
    public Map<String, String> getBatchCustomers(@RequestBody List<String> contractIds) {
        List<Contract> contracts = rentalDAO.getContractsByIds(contractIds);
        Map<String, String> map = new HashMap<>();
        for (Contract c : contracts) {
            if (c.getCustomer() != null && c.getCustomer().getId() != null) {
                map.put(c.getId(), c.getCustomer().getId());
            }
        }
        return map;
    }
}
