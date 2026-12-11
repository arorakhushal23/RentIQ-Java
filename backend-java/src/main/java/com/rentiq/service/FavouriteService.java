package com.rentiq.service;

import com.rentiq.database.DatabaseConnection;
import com.rentiq.model.Bike;
import com.rentiq.model.Car;
import com.rentiq.model.Vehicle;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Service class for managing customer favourite vehicles in MySQL using JDBC.
 * Supports adding, removing, listing, and checking favourite vehicles per customer.
 */
public class FavouriteService {

    /**
     * Adds a vehicle to a customer's favourites in MySQL.
     * Validates that the customer and vehicle exist and prevents duplicate entries.
     *
     * @param userId    The customer's user ID.
     * @param vehicleId The vehicle's ID.
     * @return Descriptive status message for the operation.
     */
    public String addFavourite(String userId, String vehicleId) {
        String inputError = validateInputs(userId, vehicleId);
        if (inputError != null) {
            return inputError;
        }

        String insertSql = "INSERT INTO favourite_vehicles (user_id, vehicle_id) VALUES (?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            CustomerLookup customer = lookupCustomer(conn, userId.trim());
            if (customer.errorMessage != null) {
                return customer.errorMessage;
            }

            VehicleLookup vehicle = lookupVehicle(conn, vehicleId.trim());
            if (vehicle.errorMessage != null) {
                return vehicle.errorMessage;
            }

            if (isFavourite(conn, customer.userId, vehicle.vehicleId)) {
                return "[Already Favourited] Vehicle '" + vehicle.name + "' [" + vehicle.vehicleId
                        + "] is already in your favourites.";
            }

            try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                insertStmt.setString(1, customer.userId);
                insertStmt.setString(2, vehicle.vehicleId);
                if (insertStmt.executeUpdate() == 1) {
                    if (!"AVAILABLE".equalsIgnoreCase(vehicle.availabilityStatus)) {
                        return "[Success] Vehicle '" + vehicle.name + "' [" + vehicle.vehicleId
                                + "] added to favourites. (Note: Currently " + vehicle.availabilityStatus
                                + " for booking.)";
                    }
                    return "[Success] Vehicle '" + vehicle.name + "' [" + vehicle.vehicleId
                            + "] added to favourites.";
                }
            } catch (SQLIntegrityConstraintViolationException dupEx) {
                return "[Already Favourited] Vehicle '" + vehicle.name + "' [" + vehicle.vehicleId
                        + "] is already in your favourites.";
            }

            return "[Error] Could not add vehicle '" + vehicle.vehicleId + "' to favourites.";

        } catch (SQLException e) {
            return "[Database Error] Unable to add vehicle to favourites: " + e.getMessage();
        }
    }

    /**
     * Removes a vehicle from a customer's own favourites in MySQL.
     * Ensures a customer can only delete rows matching their own user_id.
     *
     * @param userId    The requesting customer's user ID.
     * @param vehicleId The vehicle ID to remove.
     * @return Descriptive status message for the operation.
     */
    public String removeFavourite(String userId, String vehicleId) {
        String inputError = validateInputs(userId, vehicleId);
        if (inputError != null) {
            return inputError;
        }

        String deleteSql = "DELETE FROM favourite_vehicles WHERE UPPER(user_id) = UPPER(?) AND UPPER(vehicle_id) = UPPER(?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            CustomerLookup customer = lookupCustomer(conn, userId.trim());
            if (customer.errorMessage != null) {
                return customer.errorMessage;
            }

            VehicleLookup vehicle = lookupVehicle(conn, vehicleId.trim());
            if (vehicle.errorMessage != null) {
                return vehicle.errorMessage;
            }

            try (PreparedStatement deleteStmt = conn.prepareStatement(deleteSql)) {
                deleteStmt.setString(1, customer.userId);
                deleteStmt.setString(2, vehicle.vehicleId);
                int rowsAffected = deleteStmt.executeUpdate();
                if (rowsAffected > 0) {
                    return "[Success] Vehicle '" + vehicle.name + "' [" + vehicle.vehicleId
                            + "] removed from your favourites.";
                }
                return "[Not Found] Vehicle '" + vehicle.name + "' [" + vehicle.vehicleId
                        + "] is not in your favourites.";
            }

        } catch (SQLException e) {
            return "[Database Error] Unable to remove vehicle from favourites: " + e.getMessage();
        }
    }

    /**
     * Retrieves all favourite vehicles saved by a customer, ordered most-recently-added first.
     *
     * @param userId The customer's user ID.
     * @return List of favourite Vehicle objects.
     * @throws SQLException If a database query error occurs.
     */
    public List<Vehicle> getFavourites(String userId) throws SQLException {
        if (userId == null || userId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<Vehicle> favourites = new ArrayList<>();
        String sql = "SELECT v.* FROM favourite_vehicles f "
                + "JOIN vehicles v ON f.vehicle_id = v.vehicle_id "
                + "WHERE UPPER(f.user_id) = UPPER(?) "
                + "ORDER BY f.created_at DESC, f.favourite_id DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, userId.trim());

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    favourites.add(mapResultSetToVehicle(rs));
                }
            }
        }

        return favourites;
    }

    /**
     * Checks whether a specific vehicle is in a customer's favourites.
     *
     * @param userId    The customer's user ID.
     * @param vehicleId The vehicle ID.
     * @return true if the vehicle is favourited by the customer; false otherwise.
     * @throws SQLException If a database query error occurs.
     */
    public boolean isFavourite(String userId, String vehicleId) throws SQLException {
        if (userId == null || userId.trim().isEmpty()
                || vehicleId == null || vehicleId.trim().isEmpty()) {
            return false;
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            return isFavourite(conn, userId.trim(), vehicleId.trim());
        }
    }

    private String validateInputs(String userId, String vehicleId) {
        if (userId == null || userId.trim().isEmpty()) {
            return "[Error] Customer ID cannot be empty.";
        }
        if (vehicleId == null || vehicleId.trim().isEmpty()) {
            return "[Error] Vehicle ID cannot be empty.";
        }
        return null;
    }

    private CustomerLookup lookupCustomer(Connection conn, String userId) throws SQLException {
        String sql = "SELECT user_id, role FROM users WHERE UPPER(user_id) = UPPER(?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return CustomerLookup.error("[Error] Customer with ID '" + userId + "' does not exist.");
                }
                if (!"CUSTOMER".equalsIgnoreCase(rs.getString("role"))) {
                    return CustomerLookup.error("[Access Denied] Only customer accounts can manage favourite vehicles.");
                }
                return CustomerLookup.ok(rs.getString("user_id"));
            }
        }
    }

    private VehicleLookup lookupVehicle(Connection conn, String vehicleId) throws SQLException {
        String sql = "SELECT vehicle_id, name, availability_status FROM vehicles WHERE UPPER(vehicle_id) = UPPER(?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, vehicleId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return VehicleLookup.error("[Error] Vehicle with ID '" + vehicleId + "' does not exist.");
                }
                return VehicleLookup.ok(
                        rs.getString("vehicle_id"),
                        rs.getString("name"),
                        rs.getString("availability_status")
                );
            }
        }
    }

    private boolean isFavourite(Connection conn, String userId, String vehicleId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM favourite_vehicles "
                + "WHERE UPPER(user_id) = UPPER(?) AND UPPER(vehicle_id) = UPPER(?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, userId);
            pstmt.setString(2, vehicleId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private Vehicle mapResultSetToVehicle(ResultSet rs) throws SQLException {
        String id = rs.getString("vehicle_id");
        String name = rs.getString("name");
        String brand = rs.getString("brand");
        String model = rs.getString("model");
        String reg = rs.getString("registration_number");
        double price = rs.getDouble("price_per_day");
        double rating = rs.getDouble("rating");
        String availabilityStatus = rs.getString("availability_status");
        boolean avail = "AVAILABLE".equalsIgnoreCase(availabilityStatus);
        String type = rs.getString("vehicle_type");

        Vehicle vehicle;
        if ("Bike".equalsIgnoreCase(type)) {
            int cc = rs.getInt("engine_capacity_cc");
            boolean helmet = rs.getBoolean("helmet_included");
            vehicle = new Bike(id, brand, model, reg, price, avail, cc, helmet, rating);
        } else {
            int seats = rs.getInt("seating_capacity");
            String fuel = rs.getString("fuel_type");
            vehicle = new Car(id, brand, model, reg, price, avail, seats, fuel, rating);
        }

        vehicle.setName(name);
        vehicle.setAvailabilityStatus(availabilityStatus);
        return vehicle;
    }

    private static class CustomerLookup {
        final String userId;
        final String errorMessage;

        private CustomerLookup(String userId, String errorMessage) {
            this.userId = userId;
            this.errorMessage = errorMessage;
        }

        static CustomerLookup ok(String userId) {
            return new CustomerLookup(userId, null);
        }

        static CustomerLookup error(String message) {
            return new CustomerLookup(null, message);
        }
    }

    private static class VehicleLookup {
        final String vehicleId;
        final String name;
        final String availabilityStatus;
        final String errorMessage;

        private VehicleLookup(String vehicleId, String name, String availabilityStatus, String errorMessage) {
            this.vehicleId = vehicleId;
            this.name = name;
            this.availabilityStatus = availabilityStatus;
            this.errorMessage = errorMessage;
        }

        static VehicleLookup ok(String vehicleId, String name, String availabilityStatus) {
            return new VehicleLookup(vehicleId, name, availabilityStatus, null);
        }

        static VehicleLookup error(String message) {
            return new VehicleLookup(null, null, null, message);
        }
    }
}
