package com.rentiq.service;

import com.rentiq.database.DatabaseConnection;
import com.rentiq.model.Bike;
import com.rentiq.model.Car;
import com.rentiq.model.User;
import com.rentiq.model.Vehicle;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public class VehicleService {

    private final List<Vehicle> vehicles = new ArrayList<>();
    private final Map<String, Vehicle> vehicleMap = new HashMap<>();

    private final LinkedList<Vehicle> recentlyViewedVehicles = new LinkedList<>();
    private static final int MAX_RECENTLY_VIEWED = 10;

   
    public List<Vehicle> getAllVehicles() {
        return Collections.unmodifiableList(this.vehicles);
    }

    public Vehicle searchVehicleById(String vehicleId) {
        if (vehicleId == null || vehicleId.trim().isEmpty()) {
            return null;
        }

        return vehicleMap.get(vehicleId.trim().toUpperCase());
    }

    public List<Vehicle> searchVehicles(String keyword) {
        List<Vehicle> matches = new ArrayList<>();

        if (keyword == null || keyword.trim().isEmpty()) {
            return matches;
        }

        String clean = keyword.trim().toLowerCase();

        for (Vehicle v : vehicles) {
            boolean brandMatch = v.getBrand() != null
                    && v.getBrand().toLowerCase().contains(clean);

            boolean modelMatch = v.getModel() != null
                    && v.getModel().toLowerCase().contains(clean);

            boolean catMatch = v.getCategory() != null
                    && v.getCategory().toLowerCase().contains(clean);

            if (brandMatch || modelMatch || catMatch) {
                matches.add(v);
            }
        }

        return matches;
    }

    public void compareVehicles(String id1, String id2) {
        compareVehicles(null, id1, id2);
    }

    public void compareVehicles(String userId, String id1, String id2) {
        Vehicle v1 = searchVehicleById(id1);
        Vehicle v2 = searchVehicleById(id2);

        if (v1 == null || v2 == null) {
            System.out.println("[Comparison Error] One or both vehicle IDs do not exist in the fleet.");
            return;
        }

        recordRecentlyViewed(userId, v1);
        recordRecentlyViewed(userId, v2);

        String v1Status = v1.isAvailable() ? "AVAILABLE" : "RENTED / UNAVAILABLE";
        String v2Status = v2.isAvailable() ? "AVAILABLE" : "RENTED / UNAVAILABLE";

        String v1Details = getVehicleSpecificationSummary(v1);
        String v2Details = getVehicleSpecificationSummary(v2);

        System.out.println("\n==========================================================================================");
        System.out.println("                                VEHICLE COMPARISON ANALYSIS                               ");
        System.out.println("==========================================================================================");

        System.out.printf("%-22s | %-31s | %-31s\n",
                "Feature / Attribute",
                "Vehicle 1 [" + v1.getVehicleId() + "]",
                "Vehicle 2 [" + v2.getVehicleId() + "]");

        System.out.println("------------------------------------------------------------------------------------------");

        System.out.printf("%-22s | %-31s | %-31s\n", "Name", v1.getName(), v2.getName());
        System.out.printf("%-22s | %-31s | %-31s\n", "Category", v1.getCategory(), v2.getCategory());

        System.out.printf("%-22s | %-31s | %-31s\n",
                "Registration Plate",
                v1.getRegistrationNumber(),
                v2.getRegistrationNumber());

        System.out.printf("%-22s | %-31s | %-31s\n",
                "Daily Rate",
                Vehicle.formatInr(v1.getPricePerDay()),
                Vehicle.formatInr(v2.getPricePerDay()));

        System.out.printf("%-22s | %-31s | %-31s\n",
                "Customer Rating",
                String.format("%.1f / 5.0", v1.getRating()),
                String.format("%.1f / 5.0", v2.getRating()));

        System.out.printf("%-22s | %-31s | %-31s\n",
                "Rental Availability",
                v1Status,
                v2Status);

        System.out.printf("%-22s | %-31s | %-31s\n",
                "Class Specifications",
                v1Details,
                v2Details);

        System.out.println("------------------------------------------------------------------------------------------");

        BigDecimal p1 = BigDecimal.valueOf(v1.getPricePerDay());
        BigDecimal p2 = BigDecimal.valueOf(v2.getPricePerDay());
        int cmp = p1.compareTo(p2);

        if (cmp < 0) {
            BigDecimal diff = p2.subtract(p1);

            System.out.printf("* Price Advantage : [%s] %s is %s/day cheaper than [%s] %s.\n",
                    v1.getVehicleId(),
                    v1.getName(),
                    Vehicle.formatInr(diff),
                    v2.getVehicleId(),
                    v2.getName());

        } else if (cmp > 0) {
            BigDecimal diff = p1.subtract(p2);

            System.out.printf("* Price Advantage : [%s] %s is %s/day cheaper than [%s] %s.\n",
                    v2.getVehicleId(),
                    v2.getName(),
                    Vehicle.formatInr(diff),
                    v1.getVehicleId(),
                    v1.getName());

        } else {
            System.out.println("* Price Advantage : Both vehicles have the same daily rental rate ("
                    + Vehicle.formatInr(v1.getPricePerDay()) + ").");
        }

        System.out.println("==========================================================================================\n");
    }

    private String getVehicleSpecificationSummary(Vehicle v) {
        if (v instanceof Car) {
            Car car = (Car) v;

            return "Seats: " + car.getSeatingCapacity()
                    + ", Fuel: " + car.getFuelType();

        } else if (v instanceof Bike) {
            Bike bike = (Bike) v;

            String helmetText = bike.isHelmetIncluded() ? "Yes" : "No";

            return bike.getEngineCapacityCc() + "cc, Helmet: " + helmetText;
        }

        return "Standard Vehicle";
    }

    public void recordRecentlyViewed(Vehicle vehicle) {
        recordRecentlyViewed(null, vehicle);
    }

    public void recordRecentlyViewed(String userId, Vehicle vehicle) {
        if (vehicle == null || vehicle.getVehicleId() == null) {
            return;
        }

        addToInMemoryRecentlyViewed(vehicle);

        if (userId != null && !userId.trim().isEmpty()) {
            try {
                saveRecentlyViewedToDatabase(userId.trim(), vehicle.getVehicleId().trim());
            } catch (SQLException e) {
                System.out.println("[Database Warning] Could not persist recently viewed vehicle: " + e.getMessage());
            }
        }
    }

    private void addToInMemoryRecentlyViewed(Vehicle vehicle) {
        for (int i = 0; i < recentlyViewedVehicles.size(); i++) {
            if (recentlyViewedVehicles.get(i).getVehicleId()
                    .equalsIgnoreCase(vehicle.getVehicleId())) {

                recentlyViewedVehicles.remove(i);
                break;
            }
        }

        recentlyViewedVehicles.addFirst(vehicle);

        if (recentlyViewedVehicles.size() > MAX_RECENTLY_VIEWED) {
            recentlyViewedVehicles.removeLast();
        }
    }

    public void clearInMemoryRecentlyViewed() {
        recentlyViewedVehicles.clear();
    }

    public List<Vehicle> getRecentlyViewedVehicles() {
        return Collections.unmodifiableList(this.recentlyViewedVehicles);
    }

    public List<Vehicle> getRecentlyViewedVehicles(String userId) throws SQLException {
        if (userId == null || userId.trim().isEmpty()) {
            return getRecentlyViewedVehicles();
        }

        List<Vehicle> list = new ArrayList<>();
        String sql = "SELECT v.* FROM recently_viewed_vehicles r "
                + "JOIN vehicles v ON r.vehicle_id = v.vehicle_id "
                + "WHERE UPPER(r.user_id) = UPPER(?) "
                + "ORDER BY r.viewed_at DESC, r.id DESC "
                + "LIMIT ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, userId.trim());
            pstmt.setInt(2, MAX_RECENTLY_VIEWED);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToVehicle(rs));
                }
            }
        }

        return list;
    }

    public void loadRecentlyViewedForUser(String userId) throws SQLException {
        recentlyViewedVehicles.clear();
        if (userId == null || userId.trim().isEmpty()) {
            return;
        }
        List<Vehicle> dbRecent = getRecentlyViewedVehicles(userId);
        recentlyViewedVehicles.addAll(dbRecent);
    }

    private void saveRecentlyViewedToDatabase(String userId, String vehicleId) throws SQLException {
        String deleteExistingSql = "DELETE FROM recently_viewed_vehicles "
                + "WHERE UPPER(user_id) = UPPER(?) AND UPPER(vehicle_id) = UPPER(?)";
        String insertSql = "INSERT INTO recently_viewed_vehicles (user_id, vehicle_id, viewed_at) "
                + "VALUES (?, ?, CURRENT_TIMESTAMP(6))";
        String trimSql = "DELETE FROM recently_viewed_vehicles "
                + "WHERE UPPER(user_id) = UPPER(?) "
                + "AND id NOT IN ("
                + "  SELECT id FROM ("
                + "    SELECT id FROM recently_viewed_vehicles "
                + "    WHERE UPPER(user_id) = UPPER(?) "
                + "    ORDER BY viewed_at DESC, id DESC "
                + "    LIMIT ?"
                + "  ) AS recent_keep"
                + ")";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement delStmt = conn.prepareStatement(deleteExistingSql)) {
                    delStmt.setString(1, userId);
                    delStmt.setString(2, vehicleId);
                    delStmt.executeUpdate();
                }

                try (PreparedStatement insStmt = conn.prepareStatement(insertSql)) {
                    insStmt.setString(1, userId);
                    insStmt.setString(2, vehicleId);
                    insStmt.executeUpdate();
                }

                try (PreparedStatement trimStmt = conn.prepareStatement(trimSql)) {
                    trimStmt.setString(1, userId);
                    trimStmt.setString(2, userId);
                    trimStmt.setInt(3, MAX_RECENTLY_VIEWED);
                    trimStmt.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public void displayVehiclesSortedByPriceAsc() {
        List<Vehicle> copy = new ArrayList<>(this.vehicles);

        copy.sort(new Comparator<Vehicle>() {
            @Override
            public int compare(Vehicle v1, Vehicle v2) {
                return Double.compare(v1.getPricePerDay(), v2.getPricePerDay());
            }
        });

        displaySortedTable("Vehicles Sorted by Price: Lowest to Highest (Comparator)", copy);
    }

    public void displayVehiclesSortedByPriceDesc() {
        List<Vehicle> copy = new ArrayList<>(this.vehicles);

        copy.sort(new Comparator<Vehicle>() {
            @Override
            public int compare(Vehicle v1, Vehicle v2) {
                return Double.compare(v2.getPricePerDay(), v1.getPricePerDay());
            }
        });

        displaySortedTable("Vehicles Sorted by Price: Highest to Lowest (Comparator)", copy);
    }

    public void displayVehiclesSortedByName() {
        List<Vehicle> copy = new ArrayList<>(this.vehicles);

        copy.sort(new Comparator<Vehicle>() {
            @Override
            public int compare(Vehicle v1, Vehicle v2) {
                return v1.getName().compareToIgnoreCase(v2.getName());
            }
        });

        displaySortedTable("Vehicles Sorted by Name: Alphabetical Order (Comparator)", copy);
    }

    public void displayVehiclesSortedByRatingDesc() {
        List<Vehicle> copy = new ArrayList<>(this.vehicles);

        copy.sort(new Comparator<Vehicle>() {
            @Override
            public int compare(Vehicle v1, Vehicle v2) {
                return Double.compare(v2.getRating(), v1.getRating());
            }
        });

        displaySortedTable("Vehicles Sorted by Customer Rating: Highest First (Comparator)", copy);
    }

    private void displaySortedTable(String title, List<Vehicle> list) {
        System.out.println("\n==================== " + title + " ====================");

        System.out.printf("%-6s | %-24s | %-10s | %-16s | %-6s | %-12s\n",
                "ID", "Brand & Model", "Category", "Price/Day", "Rating", "Status");

        System.out.println("----------------------------------------------------------------------------------------");

        for (Vehicle v : list) {
            String status = v.isAvailable() ? "Available" : "Unavailable";

            System.out.printf("%-6s | %-24s | %-10s | %-16s | %-6.1f | %-12s\n",
                    v.getVehicleId(),
                    v.getName(),
                    v.getCategory(),
                    Vehicle.formatInr(v.getPricePerDay()),
                    v.getRating(),
                    status);
        }

        System.out.println("========================================================================================\n");
    }

    

    public List<Vehicle> getAllVehiclesFromDatabase() throws SQLException {
        List<Vehicle> list = new ArrayList<>();

        String sql = "SELECT * FROM vehicles ORDER BY vehicle_id ASC";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                list.add(mapResultSetToVehicle(rs));
            }
        }

        return list;
    }

    public List<Vehicle> getVehiclesByAvailabilityFromDatabase(boolean availableOnly) throws SQLException {
        List<Vehicle> list = new ArrayList<>();
        String sql = availableOnly
                ? "SELECT * FROM vehicles WHERE availability_status = 'AVAILABLE' ORDER BY vehicle_id ASC"
                : "SELECT * FROM vehicles WHERE availability_status <> 'AVAILABLE' ORDER BY vehicle_id ASC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {

            while (rs.next()) {
                list.add(mapResultSetToVehicle(rs));
            }
        }

        return list;
    }

    public Vehicle getVehicleById(String vehicleId) throws SQLException {
        if (vehicleId == null || vehicleId.trim().isEmpty()) {
            return null;
        }

        String sql = "SELECT * FROM vehicles WHERE UPPER(vehicle_id) = UPPER(?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, vehicleId.trim());

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToVehicle(rs);
                }
            }
        }

        return null;
    }

    public void addVehicle(User actor, Vehicle vehicle) throws Exception {
        UserService.requireAdmin(actor);
        addVehicle(vehicle);
    }

    public void addVehicle(Vehicle vehicle) throws Exception {
        validateVehicleData(vehicle);

        String cleanId = vehicle.getVehicleId().trim().toUpperCase();
        String cleanReg = vehicle.getRegistrationNumber().trim().toUpperCase();
        String status = vehicle.getAvailabilityStatus();
        if (!"AVAILABLE".equals(status) && !"MAINTENANCE".equals(status)) {
            throw new Exception("Validation Failed: New vehicle status must be AVAILABLE or MAINTENANCE.");
        }

        String insertSql = "INSERT INTO vehicles "
                + "(vehicle_id, name, vehicle_type, brand, model, category, registration_number, "
                + "price_per_day, rating, availability_status, seating_capacity, fuel_type, "
                + "engine_capacity_cc, helmet_included) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (vehicleIdExists(conn, cleanId)) {
                throw new Exception("Duplicate Vehicle ID: Vehicle '" + cleanId + "' already exists.");
            }
            if (registrationExists(conn, cleanReg, null)) {
                throw new Exception("Duplicate Registration Number: '" + cleanReg + "' is already registered.");
            }

            try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                pstmt.setString(1, cleanId);
                pstmt.setString(2, vehicle.getName().trim());
                pstmt.setString(3, (vehicle instanceof Bike) ? "Bike" : "Car");
                pstmt.setString(4, vehicle.getBrand().trim());
                pstmt.setString(5, vehicle.getModel().trim());
                pstmt.setString(6, (vehicle instanceof Bike) ? "Bike" : "Car");
                pstmt.setString(7, cleanReg);
                pstmt.setDouble(8, vehicle.getPricePerDay());
                pstmt.setDouble(9, vehicle.getRating());
                pstmt.setString(10, status);

                if (vehicle instanceof Car) {
                    Car car = (Car) vehicle;
                    pstmt.setInt(11, car.getSeatingCapacity());
                    pstmt.setString(12, car.getFuelType().trim());
                    pstmt.setNull(13, Types.INTEGER);
                    pstmt.setNull(14, Types.BOOLEAN);
                } else {
                    Bike bike = (Bike) vehicle;
                    pstmt.setNull(11, Types.INTEGER);
                    pstmt.setNull(12, Types.VARCHAR);
                    pstmt.setInt(13, bike.getEngineCapacityCc());
                    pstmt.setBoolean(14, bike.isHelmetIncluded());
                }

                if (pstmt.executeUpdate() != 1) {
                    throw new SQLException("Failed to insert vehicle into database.");
                }
            }
        }

        loadVehiclesFromDatabase();
    }

    public void updateVehicle(User actor, Vehicle vehicle) throws Exception {
        UserService.requireAdmin(actor);
        updateVehicle(vehicle);
    }

    public void updateVehicle(Vehicle vehicle) throws Exception {
        validateVehicleData(vehicle);

        String cleanId = vehicle.getVehicleId().trim().toUpperCase();
        String cleanReg = vehicle.getRegistrationNumber().trim().toUpperCase();

        String updateSql = "UPDATE vehicles SET name = ?, brand = ?, model = ?, "
                + "registration_number = ?, price_per_day = ?, rating = ?, "
                + "seating_capacity = ?, fuel_type = ?, engine_capacity_cc = ?, helmet_included = ? "
                + "WHERE UPPER(vehicle_id) = UPPER(?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (!vehicleIdExists(conn, cleanId)) {
                throw new Exception("Update Failed: Vehicle '" + cleanId + "' was not found.");
            }
            if (registrationExists(conn, cleanReg, cleanId)) {
                throw new Exception("Duplicate Registration Number: '" + cleanReg + "' belongs to another vehicle.");
            }

            try (PreparedStatement pstmt = conn.prepareStatement(updateSql)) {
                pstmt.setString(1, vehicle.getName().trim());
                pstmt.setString(2, vehicle.getBrand().trim());
                pstmt.setString(3, vehicle.getModel().trim());
                pstmt.setString(4, cleanReg);
                pstmt.setDouble(5, vehicle.getPricePerDay());
                pstmt.setDouble(6, vehicle.getRating());

                if (vehicle instanceof Car) {
                    Car car = (Car) vehicle;
                    pstmt.setInt(7, car.getSeatingCapacity());
                    pstmt.setString(8, car.getFuelType().trim());
                    pstmt.setNull(9, Types.INTEGER);
                    pstmt.setNull(10, Types.BOOLEAN);
                } else {
                    Bike bike = (Bike) vehicle;
                    pstmt.setNull(7, Types.INTEGER);
                    pstmt.setNull(8, Types.VARCHAR);
                    pstmt.setInt(9, bike.getEngineCapacityCc());
                    pstmt.setBoolean(10, bike.isHelmetIncluded());
                }

                pstmt.setString(11, cleanId);

                if (pstmt.executeUpdate() != 1) {
                    throw new SQLException("Failed to update vehicle in database.");
                }
            }
        }

        loadVehiclesFromDatabase();
    }

    public boolean hasActiveBookings(String vehicleId) throws SQLException {
        if (vehicleId == null || vehicleId.trim().isEmpty()) {
            return false;
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            return countBookingsForVehicle(conn, vehicleId.trim(), true) > 0;
        }
    }

    public void deleteVehicle(User actor, String vehicleId) throws Exception {
        UserService.requireAdmin(actor);
        deleteVehicle(vehicleId);
    }

    public void deleteVehicle(String vehicleId) throws Exception {
        if (vehicleId == null || vehicleId.trim().isEmpty()) {
            throw new Exception("Validation Failed: Vehicle ID cannot be empty.");
        }

        String cleanId = vehicleId.trim().toUpperCase();

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (!vehicleIdExists(conn, cleanId)) {
                throw new Exception("Delete Failed: Vehicle '" + cleanId + "' was not found.");
            }

            int activeCount = countBookingsForVehicle(conn, cleanId, true);
            if (activeCount > 0) {
                throw new Exception("Delete Blocked: Vehicle '" + cleanId
                        + "' has " + activeCount + " active booking(s) and cannot be deleted.");
            }

            int totalCount = countBookingsForVehicle(conn, cleanId, false);
            if (totalCount > 0) {
                throw new Exception("Delete Blocked: Vehicle '" + cleanId
                        + "' has " + totalCount + " historical booking record(s) in the database. "
                        + "Set its status to MAINTENANCE instead to preserve booking history.");
            }

            String deleteSql = "DELETE FROM vehicles WHERE UPPER(vehicle_id) = UPPER(?)";
            try (PreparedStatement pstmt = conn.prepareStatement(deleteSql)) {
                pstmt.setString(1, cleanId);
                if (pstmt.executeUpdate() != 1) {
                    throw new SQLException("Vehicle could not be deleted.");
                }
            }
        }

        removeFromRecentlyViewed(cleanId);
        loadVehiclesFromDatabase();
    }

    public void updateVehicleAvailability(User actor, String vehicleId, String newStatus, String reason) throws Exception {
        UserService.requireAdmin(actor);
        updateVehicleAvailability(vehicleId, newStatus, reason);
    }

    public void updateVehicleAvailability(String vehicleId, String newStatus, String reason) throws Exception {
        if (vehicleId == null || vehicleId.trim().isEmpty()) {
            throw new Exception("Validation Failed: Vehicle ID cannot be empty.");
        }
        if (newStatus == null || newStatus.trim().isEmpty()) {
            throw new Exception("Validation Failed: Availability status cannot be empty.");
        }

        String cleanId = vehicleId.trim().toUpperCase();
        String targetStatus = newStatus.trim().toUpperCase();
        if (!"AVAILABLE".equals(targetStatus)
                && !"RENTED".equals(targetStatus)
                && !"MAINTENANCE".equals(targetStatus)) {
            throw new Exception("Validation Failed: Status must be AVAILABLE, RENTED, or MAINTENANCE.");
        }

        String lockVehicleSql = "SELECT availability_status FROM vehicles WHERE UPPER(vehicle_id) = UPPER(?) FOR UPDATE";
        String updateSql = "UPDATE vehicles SET availability_status = ? WHERE UPPER(vehicle_id) = UPPER(?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                String currentStatus;
                try (PreparedStatement lockStmt = conn.prepareStatement(lockVehicleSql)) {
                    lockStmt.setString(1, cleanId);
                    try (ResultSet rs = lockStmt.executeQuery()) {
                        if (!rs.next()) {
                            throw new Exception("Vehicle '" + cleanId + "' was not found.");
                        }
                        currentStatus = rs.getString("availability_status");
                    }
                }

                int activeCount = countBookingsForVehicle(conn, cleanId, true);

                if ("AVAILABLE".equals(targetStatus) && activeCount > 0) {
                    throw new Exception("Cannot mark vehicle '" + cleanId + "' as AVAILABLE: it still has "
                            + activeCount + " active booking(s). Cancel or complete the booking(s) first.");
                }

                if ("RENTED".equals(targetStatus) && activeCount == 0) {
                    throw new Exception("Cannot mark vehicle '" + cleanId
                            + "' as RENTED without an active booking. Availability must match booking records.");
                }

                if ("MAINTENANCE".equals(targetStatus)) {
                    if (activeCount > 0) {
                        throw new Exception("Cannot mark vehicle '" + cleanId
                                + "' as MAINTENANCE while it has " + activeCount + " active booking(s).");
                    }
                    if (reason == null || reason.trim().length() < 3) {
                        throw new Exception("A valid reason (at least 3 characters) is required to mark a vehicle as MAINTENANCE.");
                    }
                }

                if (targetStatus.equalsIgnoreCase(currentStatus)) {
                    throw new Exception("Vehicle '" + cleanId + "' is already marked as " + targetStatus + ".");
                }

                try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                    updateStmt.setString(1, targetStatus);
                    updateStmt.setString(2, cleanId);
                    if (updateStmt.executeUpdate() != 1) {
                        throw new SQLException("Could not update availability status.");
                    }
                }

                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }

        loadVehiclesFromDatabase();
    }

    private void validateVehicleData(Vehicle vehicle) throws Exception {
        if (vehicle == null) {
            throw new Exception("Validation Failed: Vehicle cannot be null.");
        }
        if (vehicle.getVehicleId() == null || !vehicle.getVehicleId().trim().matches("^[A-Za-z0-9_-]{2,50}$")) {
            throw new Exception("Validation Failed: Vehicle ID must be 2-50 alphanumeric, '-' or '_' characters.");
        }
        if (vehicle.getBrand() == null || vehicle.getBrand().trim().isEmpty() || vehicle.getBrand().trim().length() > 50) {
            throw new Exception("Validation Failed: Brand must be 1-50 characters.");
        }
        if (vehicle.getModel() == null || vehicle.getModel().trim().isEmpty() || vehicle.getModel().trim().length() > 50) {
            throw new Exception("Validation Failed: Model must be 1-50 characters.");
        }
        if (vehicle.getName() == null || vehicle.getName().trim().isEmpty() || vehicle.getName().trim().length() > 100) {
            throw new Exception("Validation Failed: Vehicle name must be 1-100 characters.");
        }
        if (vehicle.getRegistrationNumber() == null || vehicle.getRegistrationNumber().trim().isEmpty()
                || vehicle.getRegistrationNumber().trim().length() > 50) {
            throw new Exception("Validation Failed: Registration number must be 1-50 characters.");
        }
        if (vehicle.getPricePerDay() <= 0 || vehicle.getPricePerDay() > 1000000.0) {
            throw new Exception("Validation Failed: Price per day must be between "
                    + Vehicle.formatInr(0.01) + " and " + Vehicle.formatInr(1000000.0) + ".");
        }
        if (vehicle.getRating() < 0.0 || vehicle.getRating() > 5.0) {
            throw new Exception("Validation Failed: Rating must be between 0.0 and 5.0.");
        }

        if (vehicle instanceof Car) {
            Car car = (Car) vehicle;
            if (car.getSeatingCapacity() <= 0) {
                throw new Exception("Validation Failed: Seating capacity must be at least 1.");
            }
            if (car.getFuelType() == null || car.getFuelType().trim().isEmpty()) {
                throw new Exception("Validation Failed: Fuel type cannot be empty for a Car.");
            }
        } else if (vehicle instanceof Bike) {
            Bike bike = (Bike) vehicle;
            if (bike.getEngineCapacityCc() <= 0) {
                throw new Exception("Validation Failed: Engine capacity (cc) must be greater than 0 for a Bike.");
            }
        } else {
            throw new Exception("Validation Failed: Vehicle must be a Car or Bike.");
        }
    }

    private boolean vehicleIdExists(Connection conn, String vehicleId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM vehicles WHERE UPPER(vehicle_id) = UPPER(?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, vehicleId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private boolean registrationExists(Connection conn, String regNumber, String excludeVehicleId) throws SQLException {
        String sql = (excludeVehicleId == null)
                ? "SELECT COUNT(*) FROM vehicles WHERE UPPER(registration_number) = UPPER(?)"
                : "SELECT COUNT(*) FROM vehicles WHERE UPPER(registration_number) = UPPER(?) AND UPPER(vehicle_id) <> UPPER(?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, regNumber);
            if (excludeVehicleId != null) {
                pstmt.setString(2, excludeVehicleId);
            }
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private int countBookingsForVehicle(Connection conn, String vehicleId, boolean activeOnly) throws SQLException {
        String sql = activeOnly
                ? "SELECT COUNT(*) FROM bookings WHERE UPPER(vehicle_id) = UPPER(?) AND booking_status IN ('CONFIRMED', 'PENDING')"
                : "SELECT COUNT(*) FROM bookings WHERE UPPER(vehicle_id) = UPPER(?)";
        try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, vehicleId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private void removeFromRecentlyViewed(String vehicleId) {
        recentlyViewedVehicles.removeIf(v ->
                v.getVehicleId() != null && v.getVehicleId().equalsIgnoreCase(vehicleId));
    }

    public void loadVehiclesFromDatabase() throws SQLException {
        List<Vehicle> databaseVehicles = getAllVehiclesFromDatabase();

        vehicles.clear();
        vehicleMap.clear();

        for (Vehicle vehicle : databaseVehicles) {
            vehicles.add(vehicle);

            vehicleMap.put(
                    vehicle.getVehicleId().trim().toUpperCase(),
                    vehicle
            );
        }

        System.out.println("Vehicles loaded from database: " + vehicles.size());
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

            vehicle = new Bike(
                    id, brand, model, reg, price, avail, cc, helmet, rating
            );

        } else {
            int seats = rs.getInt("seating_capacity");
            String fuel = rs.getString("fuel_type");

            vehicle = new Car(
                    id, brand, model, reg, price, avail, seats, fuel, rating
            );
        }

        vehicle.setName(name);
        vehicle.setAvailabilityStatus(availabilityStatus);
        return vehicle;
    }
}