package com.kttk.customerservice;

import com.kttk.customerservice.dao.UserDAO;
import model.User;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

@Service
public class CustomerService {

    private final UserDAO userDAO = new UserDAO();

    public boolean register(String username, String password) {
        if (userDAO.getUserByUsername(username) != null) {
            return false;
        }
        String hashedPassword = hashPassword(password);
        User user = new User(null, username, hashedPassword);
        return userDAO.register(user);
    }

    public User login(String username, String password) {
        User user = userDAO.getUserByUsername(username);
        if (user != null) {
            String hashedInput = hashPassword(password);
            if (user.getPassword().equals(hashedInput)) {
                return user;
            }
        }
        return null;
    }

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error hashing password", e);
        }
    }
}
