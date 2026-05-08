package com.kttk.customerservice.dao;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class CustomerServiceDAO {
    private static Connection con;

    public CustomerServiceDAO() {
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
                    jdbcURL = "jdbc:mysql://localhost:3301/customer_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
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
                System.out.println("Connect DB Successfully!");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return con;
    }

    private static void initializeDatabase(Connection connection) {
        try (PreparedStatement statement = connection.prepareStatement(
                "CREATE TABLE IF NOT EXISTS customers (" +
                        "id VARCHAR(50) PRIMARY KEY, " +
                        "name VARCHAR(255), " +
                        "date_of_birth DATE, " +
                        "gender VARCHAR(20), " +
                        "cccd VARCHAR(50), " +
                        "phone_number VARCHAR(50), " +
                        "email VARCHAR(255), " +
                        "address VARCHAR(255), " +
                        "bank_account VARCHAR(100), " +
                        "bank_name VARCHAR(255), " +
                        "status VARCHAR(50)" +
                        ");")) {
            statement.execute();
        } catch (Exception e) {
            e.printStackTrace();
        }

        try (PreparedStatement statement = connection.prepareStatement(
                "CREATE TABLE IF NOT EXISTS users (" +
                        "id VARCHAR(50) PRIMARY KEY, " +
                        "username VARCHAR(255) UNIQUE, " +
                        "password VARCHAR(255)" +
                        ");")) {
            statement.execute();
        } catch (Exception e) {
            e.printStackTrace();
        }

        if (!hasCustomerData(connection)) {
            insertSampleData(connection);
        }
    }

    private static boolean hasCustomerData(Connection connection) {
        try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM customers");
             ResultSet rs = statement.executeQuery()) {
            return rs.next() && rs.getInt(1) > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static void insertSampleData(Connection connection) {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO customers (id, name, date_of_birth, gender, cccd, phone_number, email, address, bank_account, bank_name, status) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE name = VALUES(name), date_of_birth = VALUES(date_of_birth), gender = VALUES(gender), cccd = VALUES(cccd), phone_number = VALUES(phone_number), email = VALUES(email), address = VALUES(address), bank_account = VALUES(bank_account), bank_name = VALUES(bank_name), status = VALUES(status)")) {
            insertCustomer(statement, "C001", "Nguyen Van A", "1990-04-01", "Nam", "123456789", "0987654321", "a@example.com", "Hanoi", "123456789", "Vietcombank", "Active");
            insertCustomer(statement, "C002", "Tran Thi B", "1992-07-15", "Nu", "987654321", "0912345678", "b@example.com", "Danang", "987654321", "Techcombank", "Active");
            insertCustomer(statement, "C003", "Le Van C", "1985-11-22", "Nam", "456789123", "0901234567", "c@example.com", "HCMC", "456789123", "BIDV", "Inactive");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void insertCustomer(PreparedStatement statement, String id, String name, String dob, String gender, String cccd, String phone, String email, String address, String bankAccount, String bankName, String status) throws Exception {
        statement.setString(1, id);
        statement.setString(2, name);
        statement.setDate(3, java.sql.Date.valueOf(dob));
        statement.setString(4, gender);
        statement.setString(5, cccd);
        statement.setString(6, phone);
        statement.setString(7, email);
        statement.setString(8, address);
        statement.setString(9, bankAccount);
        statement.setString(10, bankName);
        statement.setString(11, status);
        statement.executeUpdate();
    }
}
