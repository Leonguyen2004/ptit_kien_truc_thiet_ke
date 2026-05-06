package com.kttk.rentalservice.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class RentalServiceDAO {
    private static Connection con;

    public RentalServiceDAO() {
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
                    jdbcURL = "jdbc:mysql://localhost:3302/rental_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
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
                System.out.println("RentalService: Connect DB Successfully!");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return con;
    }

    private static void initializeDatabase(Connection connection) {
        try {
            // Tạo bảng boarding_houses
            try (PreparedStatement stmt = connection.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS boarding_houses (" +
                            "id VARCHAR(50) PRIMARY KEY, " +
                            "name VARCHAR(255), " +
                            "address VARCHAR(255)" +
                            ");")) {
                stmt.execute();
            }

            // Tạo bảng rooms
            try (PreparedStatement stmt = connection.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS rooms (" +
                            "id VARCHAR(50) PRIMARY KEY, " +
                            "name VARCHAR(255), " +
                            "base_price DOUBLE, " +
                            "max_tenants INT, " +
                            "status VARCHAR(50), " +
                            "boarding_house_id VARCHAR(50)" +
                            ");")) {
                stmt.execute();
            }

            // Tạo bảng services
            try (PreparedStatement stmt = connection.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS services (" +
                            "id VARCHAR(50) PRIMARY KEY, " +
                            "name VARCHAR(255), " +
                            "base_price DOUBLE, " +
                            "unit VARCHAR(100), " +
                            "type VARCHAR(50)" +
                            ");")) {
                stmt.execute();
            }

            // Tạo bảng contracts
            try (PreparedStatement stmt = connection.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS contracts (" +
                            "id VARCHAR(50) PRIMARY KEY, " +
                            "start_date DATE, " +
                            "end_date DATE, " +
                            "price_snapshot DOUBLE, " +
                            "deposit DOUBLE, " +
                            "status VARCHAR(50), " +
                            "room_id VARCHAR(50), " +
                            "customer_id VARCHAR(50)" +
                            ");")) {
                stmt.execute();
            }

            // Tạo bảng contract_services
            try (PreparedStatement stmt = connection.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS contract_services (" +
                            "id VARCHAR(50) PRIMARY KEY, " +
                            "unit_price DOUBLE, " +
                            "quantity INT, " +
                            "effective_from DATE, " +
                            "contract_id VARCHAR(50), " +
                            "service_id VARCHAR(50)" +
                            ");")) {
                stmt.execute();
            }

            // Chèn dữ liệu mẫu nếu chưa có
            if (!hasData(connection)) {
                insertSampleData(connection);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static boolean hasData(Connection connection) {
        try (PreparedStatement stmt = connection.prepareStatement("SELECT COUNT(*) FROM contracts");
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() && rs.getInt(1) > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static void insertSampleData(Connection connection) {
        try {
            // boarding_houses
            try (PreparedStatement stmt = connection.prepareStatement(
                    "INSERT INTO boarding_houses (id, name, address) VALUES (?, ?, ?) " +
                            "ON DUPLICATE KEY UPDATE name=VALUES(name)")) {
                stmt.setString(1, "BH001"); stmt.setString(2, "Nhà trọ Hà Nội"); stmt.setString(3, "123 Cầu Giấy, Hà Nội");
                stmt.executeUpdate();
            }

            // rooms
            try (PreparedStatement stmt = connection.prepareStatement(
                    "INSERT INTO rooms (id, name, base_price, max_tenants, status, boarding_house_id) VALUES (?, ?, ?, ?, ?, ?) " +
                            "ON DUPLICATE KEY UPDATE name=VALUES(name)")) {
                stmt.setString(1, "R001"); stmt.setString(2, "Phòng 101"); stmt.setDouble(3, 3000000);
                stmt.setInt(4, 2); stmt.setString(5, "Occupied"); stmt.setString(6, "BH001");
                stmt.executeUpdate();

                stmt.setString(1, "R002"); stmt.setString(2, "Phòng 102"); stmt.setDouble(3, 3500000);
                stmt.setInt(4, 2); stmt.setString(5, "Occupied"); stmt.setString(6, "BH001");
                stmt.executeUpdate();
            }

            // services
            try (PreparedStatement stmt = connection.prepareStatement(
                    "INSERT INTO services (id, name, base_price, unit, type) VALUES (?, ?, ?, ?, ?) " +
                            "ON DUPLICATE KEY UPDATE name=VALUES(name)")) {
                stmt.setString(1, "SV001"); stmt.setString(2, "Điện"); stmt.setDouble(3, 3500);
                stmt.setString(4, "kWh"); stmt.setString(5, "METERED");
                stmt.executeUpdate();

                stmt.setString(1, "SV002"); stmt.setString(2, "Nước"); stmt.setDouble(3, 15000);
                stmt.setString(4, "m3"); stmt.setString(5, "METERED");
                stmt.executeUpdate();
            }

            // contracts (kết nối với C001, C002 trong customer_db)
            try (PreparedStatement stmt = connection.prepareStatement(
                    "INSERT INTO contracts (id, start_date, end_date, price_snapshot, deposit, status, room_id, customer_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?) " +
                            "ON DUPLICATE KEY UPDATE status=VALUES(status)")) {
                stmt.setString(1, "CT001"); stmt.setDate(2, java.sql.Date.valueOf("2024-01-01"));
                stmt.setDate(3, java.sql.Date.valueOf("2024-12-31")); stmt.setDouble(4, 3000000);
                stmt.setDouble(5, 6000000); stmt.setString(6, "ACTIVE"); stmt.setString(7, "R001"); stmt.setString(8, "C001");
                stmt.executeUpdate();

                stmt.setString(1, "CT002"); stmt.setDate(2, java.sql.Date.valueOf("2024-02-01"));
                stmt.setDate(3, java.sql.Date.valueOf("2024-12-31")); stmt.setDouble(4, 3500000);
                stmt.setDouble(5, 7000000); stmt.setString(6, "ACTIVE"); stmt.setString(7, "R002"); stmt.setString(8, "C002");
                stmt.executeUpdate();
            }

            // contract_services
            try (PreparedStatement stmt = connection.prepareStatement(
                    "INSERT INTO contract_services (id, unit_price, quantity, effective_from, contract_id, service_id) VALUES (?, ?, ?, ?, ?, ?) " +
                            "ON DUPLICATE KEY UPDATE unit_price=VALUES(unit_price)")) {
                stmt.setString(1, "CS001"); stmt.setDouble(2, 3500); stmt.setObject(3, null);
                stmt.setDate(4, java.sql.Date.valueOf("2024-01-01")); stmt.setString(5, "CT001"); stmt.setString(6, "SV001");
                stmt.executeUpdate();

                stmt.setString(1, "CS002"); stmt.setDouble(2, 15000); stmt.setObject(3, null);
                stmt.setDate(4, java.sql.Date.valueOf("2024-01-01")); stmt.setString(5, "CT001"); stmt.setString(6, "SV002");
                stmt.executeUpdate();

                stmt.setString(1, "CS003"); stmt.setDouble(2, 3500); stmt.setObject(3, null);
                stmt.setDate(4, java.sql.Date.valueOf("2024-02-01")); stmt.setString(5, "CT002"); stmt.setString(6, "SV001");
                stmt.executeUpdate();

                stmt.setString(1, "CS004"); stmt.setDouble(2, 15000); stmt.setObject(3, null);
                stmt.setDate(4, java.sql.Date.valueOf("2024-02-01")); stmt.setString(5, "CT002"); stmt.setString(6, "SV002");
                stmt.executeUpdate();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
