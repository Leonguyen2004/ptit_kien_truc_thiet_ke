package com.kttk.billingservice.dao;

import model.Contract;
import model.Invoice;
import model.InvoiceDetail;
import model.Service;
import model.UtilityReading;
import model.enums.InvoiceDetailType;
import model.enums.InvoiceStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;

public class BillingDAO {

    /**
     * Module 2A - Giai đoạn 2:
     * Lấy chỉ số điện/nước theo contractId, tháng, năm.
     * Trả về List<UtilityReading> (model dùng chung).
     * UtilityReading.contract.id và UtilityReading.service.id được set.
     */
    public List<UtilityReading> getUtilityReadings(String contractId, int month, int year) {
        List<UtilityReading> result = new ArrayList<>();
        String query = "SELECT * FROM utility_readings WHERE contract_id = ? AND month = ? AND year = ?";
        Connection connection = BillingServiceDAO.getConnection();
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, contractId);
            statement.setInt(2, month);
            statement.setInt(3, year);
            ResultSet rs = statement.executeQuery();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    /**
     * Lấy bản ghi chỉ số của 1 dịch vụ cụ thể trong tháng/năm cụ thể.
     * Dùng để kiểm tra đã có bản ghi chưa và pre-fill form nếu có.
     */
    public UtilityReading getReadingForService(String contractId, String serviceId, int month, int year) {
        String query = "SELECT * FROM utility_readings WHERE contract_id = ? AND service_id = ? AND month = ? AND year = ?";
        Connection connection = BillingServiceDAO.getConnection();
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, contractId);
            statement.setString(2, serviceId);
            statement.setInt(3, month);
            statement.setInt(4, year);
            ResultSet rs = statement.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Lấy bản ghi kỳ trước (tháng trước) của 1 dịch vụ để xác định oldIndex.
     * Tìm bản ghi gần nhất trước tháng/năm đang xét (sắp xếp desc theo year, month).
     */
    public UtilityReading getPreviousMonthReading(String contractId, String serviceId, int month, int year) {
        // Tính tháng trước
        int prevMonth = month == 1 ? 12 : month - 1;
        int prevYear  = month == 1 ? year - 1 : year;
        String query = "SELECT * FROM utility_readings WHERE contract_id = ? AND service_id = ? AND year < ? " +
                       "OR (contract_id = ? AND service_id = ? AND year = ? AND month < ?) " +
                       "ORDER BY year DESC, month DESC LIMIT 1";
        Connection connection = BillingServiceDAO.getConnection();
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, contractId);
            statement.setString(2, serviceId);
            statement.setInt(3, year);
            statement.setString(4, contractId);
            statement.setString(5, serviceId);
            statement.setInt(6, year);
            statement.setInt(7, month);
            ResultSet rs = statement.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Module 2A - Giai đoạn 3:
     * Upsert chỉ số điện/nước dùng model.UtilityReading.
     * - reading.contract.id  -> contractId
     * - reading.service.id   -> serviceId
     * - reading.amountProofUrl -> URL ảnh đồng hồ
     * - Validate: newIndex >= oldIndex
     * - Upsert: UPDATE nếu đã có, INSERT nếu chưa có
     * - Gắn tự động recordAt = now()
     *
     * @return [0] "created"/"updated", [1] UtilityReading đã lưu
     */
    public Object[] upsertUtilityReading(UtilityReading reading) {
        String contractId = reading.getContract().getId();
        String serviceId = reading.getService().getId();
        int month = reading.getMonth();
        int year = reading.getYear();

        // Validate: newIndex >= oldIndex
        if (reading.getNewIndex() < reading.getOldIndex()) {
            throw new IllegalArgumentException(
                    "newIndex (" + reading.getNewIndex() + ") phải >= oldIndex (" + reading.getOldIndex() + ")");
        }

        String today = LocalDate.now().toString();
        String existingId = findExistingId(contractId, serviceId, month, year);

        if (existingId != null) {
            // UPDATE
            String updateQuery = "UPDATE utility_readings SET old_index = ?, new_index = ?, image_proof_url = ?, recorded_at = ? WHERE id = ?";
            Connection connection = BillingServiceDAO.getConnection();
            try (PreparedStatement statement = connection.prepareStatement(updateQuery)) {
                statement.setDouble(1, reading.getOldIndex());
                statement.setDouble(2, reading.getNewIndex());
                statement.setString(3, reading.getAmountProofUrl());
                statement.setDate(4, java.sql.Date.valueOf(today));
                statement.setString(5, existingId);
                statement.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
            return new Object[]{"updated", getById(existingId)};
        } else {
            // INSERT
            String newId = UUID.randomUUID().toString();
            String insertQuery = "INSERT INTO utility_readings (id, contract_id, service_id, month, year, old_index, new_index, image_proof_url, recorded_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
            Connection connection = BillingServiceDAO.getConnection();
            try (PreparedStatement statement = connection.prepareStatement(insertQuery)) {
                statement.setString(1, newId);
                statement.setString(2, contractId);
                statement.setString(3, serviceId);
                statement.setInt(4, month);
                statement.setInt(5, year);
                statement.setDouble(6, reading.getOldIndex());
                statement.setDouble(7, reading.getNewIndex());
                statement.setString(8, reading.getAmountProofUrl());
                statement.setDate(9, java.sql.Date.valueOf(today));
                statement.executeUpdate();
                return new Object[]{"created", getById(newId)};
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
        return new Object[]{"error", null};
    }

    private String findExistingId(String contractId, String serviceId, int month, int year) {
        String query = "SELECT id FROM utility_readings WHERE contract_id = ? AND service_id = ? AND month = ? AND year = ?";
        Connection connection = BillingServiceDAO.getConnection();
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, contractId);
            statement.setString(2, serviceId);
            statement.setInt(3, month);
            statement.setInt(4, year);
            ResultSet rs = statement.executeQuery();
            if (rs.next()) {
                return rs.getString("id");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private UtilityReading getById(String id) {
        String query = "SELECT * FROM utility_readings WHERE id = ?";
        Connection connection = BillingServiceDAO.getConnection();
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, id);
            ResultSet rs = statement.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private UtilityReading mapRow(ResultSet rs) throws SQLException {
        // Set contract (chỉ set id để client có thể nhận biết)
        Contract contract = new Contract();
        contract.setId(rs.getString("contract_id"));

        // Set service (chỉ set id)
        Service service = new Service();
        service.setId(rs.getString("service_id"));

        UtilityReading reading = new UtilityReading();
        reading.setId(rs.getString("id"));
        reading.setContract(contract);
        reading.setService(service);
        reading.setMonth(rs.getInt("month"));
        reading.setYear(rs.getInt("year"));
        reading.setOldIndex(rs.getDouble("old_index"));
        reading.setNewIndex(rs.getDouble("new_index"));
        reading.setAmountProofUrl(rs.getString("image_proof_url"));
        reading.setLocked(rs.getBoolean("is_locked"));
        java.sql.Date recordedAt = rs.getDate("recorded_at");
        if (recordedAt != null) {
            reading.setRecordAt(recordedAt.toLocalDate());
        }
        return reading;
    }

    // ============================================================
    // INVOICE METHODS — Module 2B
    // ============================================================

    /**
     * Lấy danh sách Invoice trong tháng/năm (dùng cho Dashboard).
     * Chỉ trả về thông tin cơ bản (id, contractId, status), không lấy InvoiceDetail.
     */
    public List<Invoice> getInvoicesByMonth(int month, int year) {
        List<Invoice> result = new ArrayList<>();
        String query = "SELECT id, contract_id, month, year, created_date, status, note " +
                "FROM invoices WHERE month = ? AND year = ?";
        Connection connection = BillingServiceDAO.getConnection();
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setInt(1, month);
            stmt.setInt(2, year);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                result.add(mapInvoiceRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    /**
     * Lấy chi tiết 1 Invoice theo invoiceId (kèm InvoiceDetail).
     */
    public Invoice getInvoiceById(String invoiceId) {
        String query = "SELECT id, contract_id, month, year, created_date, status, note " +
                "FROM invoices WHERE id = ?";
        Connection connection = BillingServiceDAO.getConnection();
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, invoiceId);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                Invoice invoice = mapInvoiceRow(rs);
                invoice.setListInvoiceDetail(getInvoiceDetails(invoiceId));
                return invoice;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Lấy InvoiceDetail theo contractId, month, year (dùng khi chưa biết invoiceId).
     */
    public Invoice getInvoiceByContract(String contractId, int month, int year) {
        String query = "SELECT id, contract_id, month, year, created_date, status, note " +
                "FROM invoices WHERE contract_id = ? AND month = ? AND year = ?";
        Connection connection = BillingServiceDAO.getConnection();
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, contractId);
            stmt.setInt(2, month);
            stmt.setInt(3, year);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                Invoice invoice = mapInvoiceRow(rs);
                invoice.setListInvoiceDetail(getInvoiceDetails(invoice.getId()));
                return invoice;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Lưu Invoice + InvoiceDetail vào DB. Trả về Invoice đã lưu (có id).
     */
    public Invoice saveInvoice(Invoice invoice) {
        String newId = UUID.randomUUID().toString();
        String insertInvoice = "INSERT INTO invoices (id, contract_id, month, year, created_date, status, note) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        Connection connection = null;
        try {
            connection = BillingServiceDAO.getConnection();
            connection.setAutoCommit(false);

            // Xóa bản ghi cũ nếu có (để tránh lỗi Duplicate Entry khi retry sau khi lỗi partial save)
            deleteInvoiceIfExists(connection, invoice.getContract().getId(), invoice.getMonth(), invoice.getYear());

            try (PreparedStatement stmt = connection.prepareStatement(insertInvoice)) {
                stmt.setString(1, newId);
                stmt.setString(2, invoice.getContract().getId());
                stmt.setInt(3, invoice.getMonth());
                stmt.setInt(4, invoice.getYear());
                stmt.setDate(5, java.sql.Date.valueOf(
                        invoice.getCreatedDate() != null ? invoice.getCreatedDate() : LocalDate.now()));
                stmt.setString(6, invoice.getStatus() != null ? invoice.getStatus().name() : "UNPAID");
                stmt.setString(7, invoice.getNote());
                stmt.executeUpdate();

                // Lưu InvoiceDetail
                if (invoice.getListInvoiceDetail() != null) {
                    String insertDetail = "INSERT INTO invoice_details (id, invoice_id, description, quantity, unit_price, amount, type, reading_id) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement detailStmt = connection.prepareStatement(insertDetail)) {
                        for (InvoiceDetail d : invoice.getListInvoiceDetail()) {
                            detailStmt.setString(1, UUID.randomUUID().toString());
                            detailStmt.setString(2, newId);
                            detailStmt.setString(3, d.getContractService() != null ? d.getContractService().getService() != null
                                    ? d.getContractService().getService().getName() : "" : "");
                            detailStmt.setDouble(4, d.getQuantity());
                            detailStmt.setDouble(5, d.getUnitPrice());
                            detailStmt.setDouble(6, d.getAmount());
                            detailStmt.setString(7, d.getType().name());
                            detailStmt.setString(8, d.getUtilityReading() != null ? d.getUtilityReading().getId() : null);
                            detailStmt.executeUpdate();
                        }
                    }
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
        return getInvoiceById(newId);
    }

    private void deleteInvoiceIfExists(Connection connection, String contractId, int month, int year) throws SQLException {
        String findQuery = "SELECT id FROM invoices WHERE contract_id = ? AND month = ? AND year = ?";
        String invoiceId = null;
        try (PreparedStatement stmt = connection.prepareStatement(findQuery)) {
            stmt.setString(1, contractId);
            stmt.setInt(2, month);
            stmt.setInt(3, year);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                invoiceId = rs.getString("id");
            }
        }
        if (invoiceId != null) {
            try (PreparedStatement d1 = connection.prepareStatement("DELETE FROM invoice_details WHERE invoice_id = ?")) {
                d1.setString(1, invoiceId);
                d1.executeUpdate();
            }
            try (PreparedStatement d2 = connection.prepareStatement("DELETE FROM invoices WHERE id = ?")) {
                d2.setString(1, invoiceId);
                d2.executeUpdate();
            }
        }
    }

    /**
     * Lưu Invoice từ raw data (description có trong InvoiceDetail thay vì từ ContractService).
     * Dùng khi Orchestrator gửi InvoiceDraft đã tính toán sẵn.
     */
    public Invoice saveInvoiceRaw(Invoice invoice, List<String> descriptions) {
        String newId = UUID.randomUUID().toString();
        String insertInvoice = "INSERT INTO invoices (id, contract_id, month, year, created_date, status, note) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        Connection connection = null;
        try {
            connection = BillingServiceDAO.getConnection();
            connection.setAutoCommit(false); // Bắt đầu transaction

            // Xóa bản ghi cũ nếu có (để tránh lỗi Duplicate Entry khi retry sau khi lỗi partial save)
            deleteInvoiceIfExists(connection, invoice.getContract().getId(), invoice.getMonth(), invoice.getYear());

            try (PreparedStatement stmt = connection.prepareStatement(insertInvoice)) {
                stmt.setString(1, newId);
                stmt.setString(2, invoice.getContract().getId());
                stmt.setInt(3, invoice.getMonth());
                stmt.setInt(4, invoice.getYear());
                stmt.setDate(5, java.sql.Date.valueOf(
                        invoice.getCreatedDate() != null ? invoice.getCreatedDate() : LocalDate.now()));
                stmt.setString(6, invoice.getStatus() != null ? invoice.getStatus().name() : "UNPAID");
                stmt.setString(7, invoice.getNote());
                stmt.executeUpdate();

                // Lưu InvoiceDetail với description từ list
                if (invoice.getListInvoiceDetail() != null) {
                    String insertDetail = "INSERT INTO invoice_details (id, invoice_id, description, quantity, unit_price, amount, type, reading_id) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                    try (PreparedStatement detailStmt = connection.prepareStatement(insertDetail)) {
                        List<InvoiceDetail> details = invoice.getListInvoiceDetail();
                        for (int i = 0; i < details.size(); i++) {
                            InvoiceDetail d = details.get(i);
                            String desc = (descriptions != null && i < descriptions.size()) ? descriptions.get(i) : "";
                            detailStmt.setString(1, UUID.randomUUID().toString());
                            detailStmt.setString(2, newId);
                            detailStmt.setString(3, desc);
                            detailStmt.setDouble(4, d.getQuantity());
                            detailStmt.setDouble(5, d.getUnitPrice());
                            detailStmt.setDouble(6, d.getAmount());
                            detailStmt.setString(7, d.getType().name());
                            detailStmt.setString(8, d.getUtilityReading() != null ? d.getUtilityReading().getId() : null);
                            detailStmt.executeUpdate();
                        }
                    }
                }
                connection.commit(); // Commit nếu tất cả thành công
            } catch (SQLException e) {
                connection.rollback(); // Rollback nếu có lỗi
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
        return getInvoiceById(newId);
    }

    /**
     * Cập nhật trạng thái thanh toán của Invoice (PAID/UNPAID).
     */
    public boolean updateInvoiceStatus(String invoiceId, InvoiceStatus status) {
        String query = "UPDATE invoices SET status = ? WHERE id = ?";
        Connection connection = BillingServiceDAO.getConnection();
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, status.name());
            stmt.setString(2, invoiceId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Lấy tất cả UtilityReading trong tháng/năm (không giới hạn contractId) — dùng cho Dashboard.
     */
    public List<UtilityReading> getAllUtilityReadingsForMonth(int month, int year) {
        List<UtilityReading> result = new ArrayList<>();
        String query = "SELECT * FROM utility_readings WHERE month = ? AND year = ?";
        Connection connection = BillingServiceDAO.getConnection();
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setInt(1, month);
            stmt.setInt(2, year);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    /**
     * Khóa 1 bản ghi UtilityReading (is_locked = 1) — gọi sau khi chốt hóa đơn.
     */
    public boolean lockUtilityReading(String id) {
        String query = "UPDATE utility_readings SET is_locked = 1 WHERE id = ?";
        Connection connection = BillingServiceDAO.getConnection();
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    // ---- private helpers ----

    private Invoice mapInvoiceRow(ResultSet rs) throws SQLException {
        Contract contract = new Contract();
        contract.setId(rs.getString("contract_id"));

        Invoice invoice = new Invoice();
        invoice.setId(rs.getString("id"));
        invoice.setContract(contract);
        invoice.setMonth(rs.getInt("month"));
        invoice.setYear(rs.getInt("year"));
        java.sql.Date createdDate = rs.getDate("created_date");
        if (createdDate != null) invoice.setCreatedDate(createdDate.toLocalDate());
        String statusStr = rs.getString("status");
        if (statusStr != null) invoice.setStatus(InvoiceStatus.valueOf(statusStr));
        invoice.setNote(rs.getString("note"));
        return invoice;
    }

    private List<InvoiceDetail> getInvoiceDetails(String invoiceId) {
        List<InvoiceDetail> details = new ArrayList<>();
        String query = "SELECT d.*, ur.image_proof_url " +
                "FROM invoice_details d " +
                "LEFT JOIN utility_readings ur ON d.reading_id = ur.id " +
                "WHERE d.invoice_id = ?";
        Connection connection = BillingServiceDAO.getConnection();
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, invoiceId);
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                InvoiceDetail detail = new InvoiceDetail();
                detail.setId(rs.getString("id"));
                detail.setQuantity(rs.getDouble("quantity"));
                detail.setUnitPrice(rs.getDouble("unit_price"));
                detail.setAmount(rs.getDouble("amount"));
                String typeStr = rs.getString("type");
                if (typeStr != null) detail.setType(InvoiceDetailType.valueOf(typeStr));

                // readingId -> set trong UtilityReading
                String readingId = rs.getString("reading_id");
                if (readingId != null) {
                    UtilityReading ur = new UtilityReading();
                    ur.setId(readingId);
                    ur.setAmountProofUrl(rs.getString("image_proof_url"));
                    detail.setUtilityReading(ur);
                }

                // Lưu description vào ContractService.service.name để Thymeleaf có thể hiển thị
                String desc = rs.getString("description");
                if (desc != null && !desc.isBlank()) {
                    model.ContractService cs = new model.ContractService();
                    model.Service svc = new model.Service();
                    svc.setName(desc);
                    cs.setService(svc);
                    detail.setContractService(cs);
                }
                details.add(detail);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return details;
    }

    /**
     * Module 3: Thống kê doanh thu theo khách hàng.
     * Tính tổng doanh thu và số lượng hóa đơn PAID của từng hợp đồng trong khoảng thời gian.
     */
    public List<Map<String, Object>> getRevenueSummary(LocalDate startDate, LocalDate endDate) {
        List<Map<String, Object>> result = new ArrayList<>();
        String query = "SELECT i.contract_id, SUM(d.amount) AS total_revenue, COUNT(DISTINCT i.id) AS total_invoices_paid " +
                       "FROM invoices i " +
                       "JOIN invoice_details d ON i.id = d.invoice_id " +
                       "WHERE i.status = 'PAID' AND i.created_date >= ? AND i.created_date <= ? " +
                       "GROUP BY i.contract_id";
        Connection connection = BillingServiceDAO.getConnection();
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setDate(1, java.sql.Date.valueOf(startDate));
            stmt.setDate(2, java.sql.Date.valueOf(endDate));
            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                Map<String, Object> map = new HashMap<>();
                map.put("contractId", rs.getString("contract_id"));
                map.put("totalRevenue", rs.getDouble("total_revenue"));
                map.put("totalInvoicesPaid", rs.getInt("total_invoices_paid"));
                result.add(map);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }
}
