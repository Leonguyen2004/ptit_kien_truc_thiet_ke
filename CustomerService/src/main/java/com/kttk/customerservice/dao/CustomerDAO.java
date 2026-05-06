package com.kttk.customerservice.dao;

import model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class CustomerDAO {

    public ArrayList<Customer> searchCustomer(String keyword) {
        ArrayList<Customer> customers = new ArrayList<>();
        String query = "SELECT * FROM customers";
        if (keyword != null && !keyword.isBlank()) {
            query += " WHERE LOWER(name) LIKE ?";
        }

        try (Connection connection = CustomerServiceDAO.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {
            if (keyword != null && !keyword.isBlank()) {
                statement.setString(1, "%" + keyword.toLowerCase() + "%");
            }
            ResultSet rs = statement.executeQuery();
            while (rs.next()) {
                customers.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return customers;
    }

    public Customer getCustomerById(String id) {
        String query = "SELECT * FROM customers WHERE id = ?";
        try (Connection connection = CustomerServiceDAO.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {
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

    // Module 2A: Lấy batch khách hàng theo danh sách ID (dùng cho BFF Aggregator Pattern)
    public List<Customer> getCustomersByIds(List<String> ids) {
        List<Customer> customers = new ArrayList<>();
        if (ids == null || ids.isEmpty()) return customers;

        String placeholders = ids.stream().map(id -> "?").collect(Collectors.joining(", "));
        String query = "SELECT * FROM customers WHERE id IN (" + placeholders + ")";

        try (Connection connection = CustomerServiceDAO.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {
            for (int i = 0; i < ids.size(); i++) {
                statement.setString(i + 1, ids.get(i));
            }
            ResultSet rs = statement.executeQuery();
            while (rs.next()) {
                customers.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return customers;
    }

    public Customer updateCustomer(String id, Customer customer) {
        String query = "UPDATE customers SET name = ?, date_of_birth = ?, gender = ?, cccd = ?, phone_number = ?, email = ?, address = ?, bank_account = ?, bank_name = ?, status = ? WHERE id = ?";
        try (Connection connection = CustomerServiceDAO.getConnection();
             PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setString(1, customer.getName());
            statement.setDate(2, customer.getDateOfBirth() == null ? null : java.sql.Date.valueOf(customer.getDateOfBirth()));
            statement.setString(3, customer.getGender());
            statement.setString(4, customer.getCccd());
            statement.setString(5, customer.getPhoneNumber());
            statement.setString(6, customer.getEmail());
            statement.setString(7, customer.getAddress());
            statement.setString(8, customer.getBankAccount());
            statement.setString(9, customer.getBankName());
            statement.setString(10, customer.getStatus());
            statement.setString(11, id);
            int updated = statement.executeUpdate();
            if (updated > 0) {
                return getCustomerById(id);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private Customer mapRow(ResultSet rs) throws SQLException {
        Customer customer = new Customer();
        customer.setId(rs.getString("id"));
        customer.setName(rs.getString("name"));
        java.sql.Date dob = rs.getDate("date_of_birth");
        if (dob != null) {
            customer.setDateOfBirth(dob.toLocalDate());
        }
        customer.setGender(rs.getString("gender"));
        customer.setCccd(rs.getString("cccd"));
        customer.setPhoneNumber(rs.getString("phone_number"));
        customer.setEmail(rs.getString("email"));
        customer.setAddress(rs.getString("address"));
        customer.setBankAccount(rs.getString("bank_account"));
        customer.setBankName(rs.getString("bank_name"));
        customer.setStatus(rs.getString("status"));
        return customer;
    }
}
