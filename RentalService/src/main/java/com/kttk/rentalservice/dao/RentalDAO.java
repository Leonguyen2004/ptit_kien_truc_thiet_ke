package com.kttk.rentalservice.dao;

import model.Contract;
import model.ContractService;
import model.Customer;
import model.Room;
import model.Service;
import model.enums.ServiceType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RentalDAO {

    /**
     * Module 2A - Giai đoạn 1:
     * Lấy danh sách hợp đồng đang ACTIVE kèm thông tin phòng và customer.
     * Trả về List<Contract> (model dùng chung).
     * contract.room được set (id + name).
     * contract.customer được set với chỉ id (BFF sẽ enrich thêm thông tin từ CustomerService).
     */
    public List<Contract> getActiveContracts() {
        List<Contract> result = new ArrayList<>();
        String query = "SELECT c.id AS contract_id, c.customer_id, r.id AS room_id, r.name AS room_name " +
                "FROM contracts c JOIN rooms r ON c.room_id = r.id " +
                "WHERE c.status = 'ACTIVE'";
        try (Connection connection = RentalServiceDAO.getConnection();
             PreparedStatement statement = connection.prepareStatement(query);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                result.add(mapContractRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    /**
     * Module 2A - Giai đoạn 1 (hỗ trợ BFF):
     * Tra cứu contract (kèm customer.id, room) từ danh sách contractId.
     * Trả về List<Contract>.
     */
    public List<Contract> getContractsByIds(List<String> contractIds) {
        List<Contract> result = new ArrayList<>();
        if (contractIds == null || contractIds.isEmpty()) return result;

        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < contractIds.size(); i++) {
            placeholders.append(i == 0 ? "?" : ", ?");
        }
        String query = "SELECT c.id AS contract_id, c.customer_id, r.id AS room_id, r.name AS room_name " +
                "FROM contracts c JOIN rooms r ON c.room_id = r.id " +
                "WHERE c.id IN (" + placeholders + ")";

        try (Connection connection = RentalServiceDAO.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {
            for (int i = 0; i < contractIds.size(); i++) {
                statement.setString(i + 1, contractIds.get(i));
            }
            ResultSet rs = statement.executeQuery();
            while (rs.next()) {
                result.add(mapContractRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    /**
     * Module 2A - Giai đoạn 2:
     * Lấy danh sách ContractService (dịch vụ đo đếm) của 1 hợp đồng.
     * Trả về List<ContractService> (model dùng chung).
     */
    public List<ContractService> getMeteredServicesByContractId(String contractId) {
        List<ContractService> result = new ArrayList<>();
        String query = "SELECT cs.id, cs.unit_price, cs.quantity, cs.effective_from, " +
                "s.id AS svc_id, s.name AS svc_name, s.base_price, s.unit, s.type " +
                "FROM contract_services cs " +
                "JOIN services s ON cs.service_id = s.id " +
                "WHERE cs.contract_id = ? AND s.type = 'METERED'";

        try (Connection connection = RentalServiceDAO.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, contractId);
            ResultSet rs = statement.executeQuery();
            while (rs.next()) {
                Service service = new Service();
                service.setId(rs.getString("svc_id"));
                service.setName(rs.getString("svc_name"));
                service.setBasePrice(rs.getDouble("base_price"));
                service.setUnit(rs.getString("unit"));
                service.setType(ServiceType.valueOf(rs.getString("type")));

                ContractService cs = new ContractService();
                cs.setId(rs.getString("id"));
                cs.setUnitPrice(rs.getDouble("unit_price"));
                cs.setQuantity(rs.getInt("quantity"));
                java.sql.Date effectiveFrom = rs.getDate("effective_from");
                if (effectiveFrom != null) {
                    cs.setEffectiveFrom(effectiveFrom.toLocalDate());
                }
                cs.setService(service);
                result.add(cs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    /**
     * Module 2B: Lấy chi tiết 1 hợp đồng theo contractId (kèm priceSnapshot, room, customerId).
     */
    public Contract getContractById(String contractId) {
        String query = "SELECT c.id AS contract_id, c.customer_id, c.price_snapshot, " +
                "r.id AS room_id, r.name AS room_name " +
                "FROM contracts c JOIN rooms r ON c.room_id = r.id " +
                "WHERE c.id = ?";
        try (Connection connection = RentalServiceDAO.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, contractId);
            ResultSet rs = statement.executeQuery();
            if (rs.next()) {
                Room room = new Room();
                room.setId(rs.getString("room_id"));
                room.setName(rs.getString("room_name"));

                Customer customer = new Customer();
                customer.setId(rs.getString("customer_id"));

                Contract contract = new Contract();
                contract.setId(rs.getString("contract_id"));
                contract.setPriceSnapshot(rs.getDouble("price_snapshot"));
                contract.setRoom(room);
                contract.setCustomer(customer);
                return contract;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Module 2B: Lấy tất cả ContractService (bao gồm cả FIXED lẫn METERED) của 1 hợp đồng.
     */
    public List<ContractService> getAllServicesByContractId(String contractId) {
        List<ContractService> result = new ArrayList<>();
        String query = "SELECT cs.id, cs.unit_price, cs.quantity, cs.effective_from, " +
                "s.id AS svc_id, s.name AS svc_name, s.base_price, s.unit, s.type " +
                "FROM contract_services cs " +
                "JOIN services s ON cs.service_id = s.id " +
                "WHERE cs.contract_id = ?";

        try (Connection connection = RentalServiceDAO.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, contractId);
            ResultSet rs = statement.executeQuery();
            while (rs.next()) {
                Service service = new Service();
                service.setId(rs.getString("svc_id"));
                service.setName(rs.getString("svc_name"));
                service.setBasePrice(rs.getDouble("base_price"));
                service.setUnit(rs.getString("unit"));
                service.setType(ServiceType.valueOf(rs.getString("type")));

                ContractService cs = new ContractService();
                cs.setId(rs.getString("id"));
                cs.setUnitPrice(rs.getDouble("unit_price"));
                cs.setQuantity(rs.getInt("quantity"));
                java.sql.Date effectiveFrom = rs.getDate("effective_from");
                if (effectiveFrom != null) {
                    cs.setEffectiveFrom(effectiveFrom.toLocalDate());
                }
                cs.setService(service);
                result.add(cs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    /**
     * Map một row SQL thành Contract.
     * customer_id từ DB -> Customer object với id được set.
     * room_id, room_name -> Room object với id, name được set.
     */
    private Contract mapContractRow(ResultSet rs) throws SQLException {
        // Room: set id + name từ JOIN
        Room room = new Room();
        room.setId(rs.getString("room_id"));
        room.setName(rs.getString("room_name"));

        // Customer: chỉ set id (BFF sẽ gọi CustomerService để lấy thêm thông tin)
        Customer customer = new Customer();
        customer.setId(rs.getString("customer_id"));

        Contract contract = new Contract();
        contract.setId(rs.getString("contract_id"));
        contract.setRoom(room);
        contract.setCustomer(customer);
        return contract;
    }
}
