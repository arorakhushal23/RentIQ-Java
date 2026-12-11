package com.rentiq.service;

import com.rentiq.database.DatabaseConnection;
import com.rentiq.model.Admin;
import com.rentiq.model.Customer;
import com.rentiq.model.User;
import com.rentiq.model.Vehicle;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class UserService {

    private static final String PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final String PBKDF2_PREFIX = "pbkdf2$";
    private static final int PBKDF2_ITERATIONS = 65536;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BITS = 256;
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern INDIAN_PHONE_PATTERN = Pattern.compile("^(\\+91)?[6-9][0-9]{9}$");

    public static boolean isAdmin(User user) {
        return user instanceof Admin;
    }

    public static boolean isCustomer(User user) {
        return user instanceof Customer;
    }

    public static void requireAdmin(User user) {
        if (!(user instanceof Admin)) {
            throw new SecurityException("Access Denied: Administrator privileges are required.");
        }
    }

    public static void requireCustomer(User user) {
        if (!(user instanceof Customer)) {
            throw new SecurityException("Access Denied: Customer account is required.");
        }
    }

    public static void validateEmailFormat(String email) throws Exception {
        if (email == null || email.trim().isEmpty()) {
            throw new Exception("Validation Failed: Email address cannot be empty.");
        }
        String cleanEmail = email.trim();
        if (cleanEmail.length() > 100 || !EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            throw new Exception("Validation Failed: Invalid email format (e.g. user@example.com).");
        }
    }

    public static void validatePasswordInput(String password) throws Exception {
        if (password == null || password.trim().isEmpty()) {
            throw new Exception("Validation Failed: Password cannot be empty.");
        }
        if (password.length() < MIN_PASSWORD_LENGTH || password.length() > 100) {
            throw new Exception("Validation Failed: Password must be between "
                    + MIN_PASSWORD_LENGTH + " and 100 characters.");
        }
    }

    public static String normalizeAndValidateIndianPhone(String phone) throws Exception {
        if (phone == null || phone.trim().isEmpty()) {
            throw new Exception("Validation Failed: Phone number cannot be empty.");
        }
        String compact = phone.trim().replaceAll("[\\s-]+", "");
        if (!INDIAN_PHONE_PATTERN.matcher(compact).matches()) {
            throw new Exception("Validation Failed: Enter a valid 10-digit Indian mobile number starting with 6, 7, 8, or 9 "
                    + "(e.g. 9876543210, +919876543210, or +91 98765 43210).");
        }
        return User.formatIndianPhone(compact);
    }

    public static void validatePhoneFormat(String phone) throws Exception {
        normalizeAndValidateIndianPhone(phone);
    }

    public void validateUserInput(String name, String email, String phone) throws Exception {
        if (name == null || name.trim().length() < 2 || name.trim().length() > 100) {
            throw new Exception("Validation Failed: Name must be between 2 and 100 characters.");
        }

        validateEmailFormat(email);
        validatePhoneFormat(phone);

        if (emailExists(email.trim())) {
            throw new Exception("Registration Failed: Email is already registered.");
        }
    }

    public Customer registerCustomer(String name, String email, String phone,
            String password, String drivingLicense) throws Exception {

        validateUserInput(name, email, phone);
        validatePasswordInput(password);

        if (drivingLicense == null || drivingLicense.trim().length() < 3 || drivingLicense.trim().length() > 50) {
            throw new Exception("Validation Failed: Driving license must be between 3 and 50 characters.");
        }

        String normalizedPhone = normalizeAndValidateIndianPhone(phone);
        String userId = generateUserId("U");

        Customer customer = new Customer(
                userId,
                name.trim(),
                email.trim().toLowerCase(),
                password,
                normalizedPhone,
                drivingLicense.trim());

        if (!saveUserToDatabase(customer)) {
            throw new Exception("Registration Failed: Could not save customer to database.");
        }

        customer.setPassword("");

        System.out.println("[UserService] Successfully registered Customer: "
                + customer.getName() + " (ID: " + customer.getUserId() + ")");

        return customer;
    }

    public Admin registerAdmin(String name, String email, String phone,
            String password, String department, String adminRole) throws Exception {

        validateUserInput(name, email, phone);
        validatePasswordInput(password);

        String dept = (department != null) ? department.trim() : "";
        String role = (adminRole != null) ? adminRole.trim() : "";
        if (dept.isEmpty() || dept.length() > 100) {
            throw new Exception("Validation Failed: Department cannot be empty (max 100 characters).");
        }
        if (role.isEmpty() || role.length() > 100) {
            throw new Exception("Validation Failed: Admin role cannot be empty (max 100 characters).");
        }

        String normalizedPhone = normalizeAndValidateIndianPhone(phone);
        String userId = generateUserId("A");

        Admin admin = new Admin(
                userId,
                name.trim(),
                email.trim().toLowerCase(),
                password,
                normalizedPhone,
                dept,
                role);

        if (!saveUserToDatabase(admin)) {
            throw new Exception("Registration Failed: Could not save admin to database.");
        }

        admin.setPassword("");

        return admin;
    }

    private String generateUserId(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }

    private boolean emailExists(String email) throws SQLException {
        String sql = "SELECT COUNT(*) FROM users WHERE email = ?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, email.trim().toLowerCase());

            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    public User findUserById(String userId) {
        try {
            return getUserFromDatabase(userId);
        } catch (SQLException e) {
            System.out.println("[Database Error] Unable to find user: " + e.getMessage());
            return null;
        }
    }

    public User authenticate(String email, String password) {
        if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
            return null;
        }

        try {
            validateEmailFormat(email);
        } catch (Exception e) {
            return null;
        }

        try {
            User user = getUserByEmailFromDatabase(email);

            if (user != null && verifyPassword(password, user.getPassword())) {
                if (isLegacySha256Hash(user.getPassword())) {
                    String upgradedHash = hashPassword(password);
                    updatePasswordHashInDatabase(user.getUserId(), upgradedHash);
                }
                user.setPassword("");
                return user;
            }

        } catch (SQLException e) {
            System.out.println("[Database Error] Login failed: " + e.getMessage());
        }

        return null;
    }

    public Admin authenticateAdmin(String email, String password) {
        User user = authenticate(email, password);
        if (user == null) {
            return null;
        }
        if (!(user instanceof Admin)) {
            throw new SecurityException("Access Denied: Only administrator accounts can use Admin Login.");
        }
        return (Admin) user;
    }

    private void updatePasswordHashInDatabase(String userId, String passwordHash) throws SQLException {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, passwordHash);
            pstmt.setString(2, userId);
            pstmt.executeUpdate();
        }
    }

    public boolean saveUserToDatabase(User user) throws SQLException {
        if (user == null || user.getUserId() == null) {
            return false;
        }

        String rawOrHashed = user.getPassword();
        String passwordHash = isPbkdf2Hash(rawOrHashed)
                ? rawOrHashed
                : hashPassword(rawOrHashed);

        String sql = "INSERT INTO users (user_id, name, email, password_hash, phone, role, "
                + "driving_license_number, department, admin_role) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, user.getUserId().trim());
            pstmt.setString(2, user.getName().trim());
            pstmt.setString(3, user.getEmail().trim().toLowerCase());
            pstmt.setString(4, passwordHash);
            pstmt.setString(5, User.formatIndianPhone(user.getPhone()));

            if (user instanceof Admin) {
                Admin admin = (Admin) user;

                pstmt.setString(6, "ADMIN");
                pstmt.setNull(7, Types.VARCHAR);
                pstmt.setString(8, admin.getDepartment());
                pstmt.setString(9, admin.getAdminRole());

            } else if (user instanceof Customer) {
                Customer customer = (Customer) user;

                pstmt.setString(6, "CUSTOMER");
                pstmt.setString(7, customer.getDrivingLicenseNumber());
                pstmt.setNull(8, Types.VARCHAR);
                pstmt.setNull(9, Types.VARCHAR);

            } else {
                return false;
            }

            return pstmt.executeUpdate() > 0;
        }
    }

    public User getUserFromDatabase(String userId) throws SQLException {
        if (userId == null || userId.trim().isEmpty()) {
            return null;
        }

        String sql = "SELECT * FROM users WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, userId.trim());

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
        }

        return null;
    }

    public User getUserByEmailFromDatabase(String email) throws SQLException {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }

        String sql = "SELECT * FROM users WHERE email = ?";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, email.trim().toLowerCase());

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
        }

        return null;
    }

    public List<Customer> getAllCustomers(User actor) throws SQLException {
        requireAdmin(actor);
        return getAllCustomers();
    }

    public List<Customer> getAllCustomers() throws SQLException {
        List<Customer> customers = new ArrayList<>();
        String sql = "SELECT user_id, name, email, phone, driving_license_number "
                + "FROM users WHERE role = 'CUSTOMER' ORDER BY created_at DESC, user_id ASC";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql);
                ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                customers.add(mapResultSetToSafeCustomer(rs));
            }
        }

        return customers;
    }

    public List<Customer> searchCustomer(User actor, String query) throws SQLException {
        requireAdmin(actor);
        return searchCustomer(query);
    }

    public List<Customer> searchCustomer(String query) throws SQLException {
        if (query == null || query.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<Customer> matches = new ArrayList<>();
        String pattern = "%" + query.trim().toLowerCase() + "%";
        String sql = "SELECT user_id, name, email, phone, driving_license_number "
                + "FROM users WHERE role = 'CUSTOMER' "
                + "AND (LOWER(user_id) LIKE ? OR LOWER(name) LIKE ? OR LOWER(email) LIKE ?) "
                + "ORDER BY user_id ASC";

        try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, pattern);
            pstmt.setString(2, pattern);
            pstmt.setString(3, pattern);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    matches.add(mapResultSetToSafeCustomer(rs));
                }
            }
        }

        return matches;
    }

    private Customer mapResultSetToSafeCustomer(ResultSet rs) throws SQLException {
        return new Customer(
                rs.getString("user_id"),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("phone"),
                rs.getString("driving_license_number")
        );
    }

    public void displayDatabaseStatistics() throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM users) AS total_users, "
                + "(SELECT COUNT(*) FROM users WHERE role = 'CUSTOMER') AS customer_count, "
                + "(SELECT COUNT(*) FROM users WHERE role = 'ADMIN') AS admin_count, "
                + "(SELECT COUNT(*) FROM vehicles) AS total_vehicles, "
                + "(SELECT COUNT(*) FROM vehicles WHERE vehicle_type = 'Car') AS car_count, "
                + "(SELECT COUNT(*) FROM vehicles WHERE vehicle_type = 'Bike') AS bike_count, "
                + "(SELECT COUNT(*) FROM vehicles WHERE availability_status = 'AVAILABLE') AS available_vehicles, "
                + "(SELECT COUNT(*) FROM vehicles WHERE availability_status = 'RENTED') AS rented_vehicles, "
                + "(SELECT COUNT(*) FROM vehicles WHERE availability_status = 'MAINTENANCE') AS maintenance_vehicles, "
                + "(SELECT COUNT(*) FROM bookings) AS total_bookings, "
                + "(SELECT COUNT(*) FROM bookings WHERE booking_status = 'CONFIRMED') AS confirmed_bookings, "
                + "(SELECT COUNT(*) FROM bookings WHERE booking_status = 'PENDING') AS pending_bookings, "
                + "(SELECT COUNT(*) FROM bookings WHERE booking_status = 'COMPLETED') AS completed_bookings, "
                + "(SELECT COUNT(*) FROM bookings WHERE booking_status = 'CANCELLED') AS cancelled_bookings, "
                + "(SELECT COALESCE(SUM(total_amount), 0.00) FROM bookings WHERE booking_status IN ('CONFIRMED', 'COMPLETED')) AS total_revenue";

        try (Connection conn = DatabaseConnection.getConnection();
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery(sql)) {

            if (rs.next()) {
                System.out.println("========== MySQL Database Statistics ==========");
                System.out.println("Users:");
                System.out.println("  Total Users          : " + rs.getInt("total_users"));
                System.out.println("  - Customers          : " + rs.getInt("customer_count"));
                System.out.println("  - Admins             : " + rs.getInt("admin_count"));
                System.out.println("Vehicles:");
                System.out.println("  Total Vehicles       : " + rs.getInt("total_vehicles")
                        + " (Cars: " + rs.getInt("car_count") + ", Bikes: " + rs.getInt("bike_count") + ")");
                System.out.println("  - Available          : " + rs.getInt("available_vehicles"));
                System.out.println("  - Rented             : " + rs.getInt("rented_vehicles"));
                System.out.println("  - Maintenance        : " + rs.getInt("maintenance_vehicles"));
                System.out.println("Bookings:");
                System.out.println("  Total Bookings       : " + rs.getInt("total_bookings"));
                System.out.println("  - Confirmed          : " + rs.getInt("confirmed_bookings"));
                System.out.println("  - Pending            : " + rs.getInt("pending_bookings"));
                System.out.println("  - Completed          : " + rs.getInt("completed_bookings"));
                System.out.println("  - Cancelled          : " + rs.getInt("cancelled_bookings"));
                System.out.println("  Revenue (Conf+Comp)  : "
                        + Vehicle.formatInr(rs.getBigDecimal("total_revenue")));
                System.out.println("===============================================");
            }
        }
    }

    private User mapResultSetToUser(ResultSet rs) throws SQLException {
        String id = rs.getString("user_id");
        String name = rs.getString("name");
        String email = rs.getString("email");
        String passwordHash = rs.getString("password_hash");
        String phone = rs.getString("phone");
        String role = rs.getString("role");

        if ("ADMIN".equalsIgnoreCase(role)) {
            String dept = rs.getString("department");
            String title = rs.getString("admin_role");

            return new Admin(id, name, email, passwordHash, phone, dept, title);
        }

        String license = rs.getString("driving_license_number");

        return new Customer(id, name, email, passwordHash, phone, license);
    }

    public static boolean isPbkdf2Hash(String hash) {
        return hash != null && hash.startsWith(PBKDF2_PREFIX);
    }

    public static boolean isLegacySha256Hash(String hash) {
        return hash != null && hash.length() == 64 && hash.matches("^[0-9a-fA-F]+$");
    }

    public static String hashPassword(String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            return "";
        }

        try {
            byte[] salt = new byte[SALT_BYTES];
            new SecureRandom().nextBytes(salt);
            byte[] derived = pbkdf2(rawPassword.toCharArray(), salt, PBKDF2_ITERATIONS, HASH_BITS);
            return PBKDF2_PREFIX
                    + PBKDF2_ITERATIONS
                    + "$" + Base64.getEncoder().encodeToString(salt)
                    + "$" + Base64.getEncoder().encodeToString(derived);
        } catch (Exception e) {
            throw new IllegalStateException("Password hashing failed.", e);
        }
    }

    public static boolean verifyPassword(String rawPassword, String storedHash) {
        if (rawPassword == null || rawPassword.isEmpty() || storedHash == null || storedHash.isEmpty()) {
            return false;
        }

        if (isPbkdf2Hash(storedHash)) {
            try {
                String[] parts = storedHash.split("\\$");
                if (parts.length != 4) {
                    return false;
                }
                int iterations = Integer.parseInt(parts[1]);
                byte[] salt = Base64.getDecoder().decode(parts[2]);
                byte[] expectedHash = Base64.getDecoder().decode(parts[3]);
                byte[] actualHash = pbkdf2(rawPassword.toCharArray(), salt, iterations, expectedHash.length * 8);
                return MessageDigest.isEqual(actualHash, expectedHash);
            } catch (Exception e) {
                return false;
            }
        }

        if (isLegacySha256Hash(storedHash)) {
            byte[] actualHex = legacySha256Hex(rawPassword).getBytes(StandardCharsets.UTF_8);
            byte[] expectedHex = storedHash.toLowerCase().getBytes(StandardCharsets.UTF_8);
            return MessageDigest.isEqual(actualHex, expectedHex);
        }

        return false;
    }

    private static byte[] pbkdf2(char[] password, byte[] salt, int iterations, int keyLengthBits) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, keyLengthBits);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM);
            return skf.generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    public static String legacySha256Hex(String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            return "";
        }

        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(rawPassword.getBytes(StandardCharsets.UTF_8));

            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Legacy SHA-256 hashing failed.", e);
        }
    }
}