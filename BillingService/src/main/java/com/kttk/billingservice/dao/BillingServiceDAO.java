package com.kttk.billingservice.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class BillingServiceDAO {
    private static Connection con;

    public BillingServiceDAO() {
    }

    public static synchronized Connection getConnection() {
        try {
            if (con == null || con.isClosed() || !con.isValid(2)) {
                if (con != null) {
                    try {
                        con.close();
                    } catch (Exception ignored) {
                    }
                }
                String jdbcURL = System.getenv("JDBC_URL");
                if (jdbcURL == null || jdbcURL.isBlank()) {
                    jdbcURL = "jdbc:mysql://localhost:3303/billing_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
                }
                String jdbcUserName = System.getenv("JDBC_USERNAME");
                if (jdbcUserName == null || jdbcUserName.isBlank()) {
                    jdbcUserName = "sa";
                }
                String jdbcPassword = System.getenv("JDBC_PASSWORD");
                if (jdbcPassword == null) {
                    jdbcPassword = "sapass";
                }
                Class.forName("com.mysql.cj.jdbc.Driver");
                con = DriverManager.getConnection(jdbcURL, jdbcUserName, jdbcPassword);
                initializeDatabase(con);
                System.out.println("BillingService: Connect DB Successfully!");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return con;
    }

    private static void initializeDatabase(Connection connection) {
        try {
            // Bảng utility_readings: lưu chỉ số điện/nước
            try (PreparedStatement stmt = connection.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS utility_readings (" +
                            "id VARCHAR(50) PRIMARY KEY, " +
                            "contract_id VARCHAR(50) NOT NULL, " +
                            "service_id VARCHAR(50) NOT NULL, " +
                            "month INT NOT NULL, " +
                            "year INT NOT NULL, " +
                            "old_index DOUBLE NOT NULL DEFAULT 0, " +
                            "new_index DOUBLE NOT NULL DEFAULT 0, " +
                            "image_proof_url VARCHAR(500), " +
                            "recorded_at DATE NOT NULL, " +
                            "is_locked TINYINT(1) NOT NULL DEFAULT 0, " +
                            "UNIQUE KEY uq_reading (contract_id, service_id, month, year)" +
                            ");")) {
                stmt.execute();
            }

            // Bảng invoices: lưu hóa đơn hàng tháng
            try (PreparedStatement stmt = connection.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS invoices (" +
                            "id VARCHAR(50) PRIMARY KEY, " +
                            "contract_id VARCHAR(50) NOT NULL, " +
                            "month INT NOT NULL, " +
                            "year INT NOT NULL, " +
                            "created_date DATE NOT NULL, " +
                            "status VARCHAR(20) NOT NULL DEFAULT 'UNPAID', " +
                            "note VARCHAR(1000), " +
                            "UNIQUE KEY uq_invoice (contract_id, month, year)" +
                            ");")) {
                stmt.execute();
            }

            // Bảng invoice_details: chi tiết từng dòng hóa đơn
            try (PreparedStatement stmt = connection.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS invoice_details (" +
                            "id VARCHAR(50) PRIMARY KEY, " +
                            "invoice_id VARCHAR(50) NOT NULL, " +
                            "description VARCHAR(500), " +
                            "quantity DOUBLE NOT NULL DEFAULT 1, " +
                            "unit_price DOUBLE NOT NULL DEFAULT 0, " +
                            "amount DOUBLE NOT NULL DEFAULT 0, " +
                            "type VARCHAR(30) NOT NULL, " +
                            "reading_id VARCHAR(50) " +
                            ");")) {
                stmt.execute();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
