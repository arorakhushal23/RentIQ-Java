package com.rentiq.service;

import com.rentiq.database.DatabaseConnection;
import com.rentiq.model.Bike;
import com.rentiq.model.Booking;
import com.rentiq.model.Car;
import com.rentiq.model.Customer;
import com.rentiq.model.User;
import com.rentiq.model.Vehicle;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class BookingService {

    public static final String UNAVAILABLE_BOOKING_MESSAGE =
            "This vehicle is currently unavailable and cannot be booked.";

    public static boolean isStatusAvailable(String availabilityStatus) {
        return "AVAILABLE".equalsIgnoreCase(availabilityStatus != null ? availabilityStatus.trim() : "");
    }

    /**
     * Validates that the vehicle exists and currently has AVAILABLE status in MySQL.
     */
    public void validateVehicleAvailableForBooking(String vehicleId) throws Exception {
        if (vehicleId == null || vehicleId.trim().isEmpty()) {
            throw new IllegalArgumentException("Vehicle ID cannot be empty.");
        }

        String sql = "SELECT availability_status FROM vehicles WHERE UPPER(vehicle_id) = UPPER(?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, vehicleId.trim());
            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Vehicle '" + vehicleId.trim() + "' was not found.");
                }
                if (!isStatusAvailable(rs.getString("availability_status"))) {
                    throw new IllegalStateException(UNAVAILABLE_BOOKING_MESSAGE);
                }
            }
        }
    }

    public static void validateBookingDates(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start date and end date cannot be null.");
        }
        if (startDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Start date cannot be in the past.");
        }
        if (!endDate.isAfter(startDate)) {
            throw new IllegalArgumentException("End date must be after start date (minimum 1 rental day).");
        }
    }

    public static int calculateRentalDays(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null || !endDate.isAfter(startDate)) {
            throw new IllegalArgumentException("End date must be after start date.");
        }
        return (int) ChronoUnit.DAYS.between(startDate, endDate);
    }

    public static BigDecimal calculateTotalAmount(BigDecimal pricePerDay, int rentalDays) {
        if (pricePerDay == null || pricePerDay.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Price per day must be non-negative.");
        }
        if (rentalDays <= 0) {
            throw new IllegalArgumentException("Rental duration must be at least 1 day.");
        }
        return pricePerDay.multiply(BigDecimal.valueOf(rentalDays)).setScale(2, RoundingMode.HALF_UP);
    }

    public static boolean datesOverlap(LocalDate newStart, LocalDate newEnd,
                                       LocalDate existingStart, LocalDate existingEnd) {
        if (newStart == null || newEnd == null || existingStart == null || existingEnd == null) {
            return false;
        }
        return newStart.isBefore(existingEnd) && newEnd.isAfter(existingStart);
    }

    public BigDecimal getVehiclePriceFromDatabase(String vehicleId) throws Exception {
        if (vehicleId == null || vehicleId.trim().isEmpty()) {
            throw new Exception("Vehicle ID cannot be empty.");
        }

        String sql = "SELECT price_per_day FROM vehicles WHERE UPPER(vehicle_id) = UPPER(?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, vehicleId.trim());

            try (ResultSet rs = statement.executeQuery()) {
                if (!rs.next()) {
                    throw new Exception("Vehicle '" + vehicleId.trim() + "' was not found in database.");
                }
                return rs.getBigDecimal("price_per_day");
            }
        }
    }

    public boolean isVehicleAvailableForDates(String vehicleId, LocalDate startDate, LocalDate endDate) throws Exception {
        if (vehicleId == null || vehicleId.trim().isEmpty()) {
            throw new Exception("Vehicle ID cannot be empty.");
        }
        validateBookingDates(startDate, endDate);

        String vehicleSql = "SELECT availability_status FROM vehicles WHERE UPPER(vehicle_id) = UPPER(?)";
        String overlapSql = "SELECT COUNT(*) FROM bookings "
                + "WHERE UPPER(vehicle_id) = UPPER(?) "
                + "AND booking_status IN ('CONFIRMED', 'PENDING') "
                + "AND start_date < ? AND end_date > ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            try (PreparedStatement vehicleStmt = connection.prepareStatement(vehicleSql)) {
                vehicleStmt.setString(1, vehicleId.trim());
                try (ResultSet rs = vehicleStmt.executeQuery()) {
                    if (!rs.next()) {
                        throw new Exception("Vehicle '" + vehicleId.trim() + "' was not found.");
                    }
                    if (!isStatusAvailable(rs.getString("availability_status"))) {
                        return false;
                    }
                }
            }

            try (PreparedStatement overlapStmt = connection.prepareStatement(overlapSql)) {
                overlapStmt.setString(1, vehicleId.trim());
                overlapStmt.setDate(2, Date.valueOf(endDate));
                overlapStmt.setDate(3, Date.valueOf(startDate));
                try (ResultSet rs = overlapStmt.executeQuery()) {
                    return rs.next() && rs.getInt(1) == 0;
                }
            }
        }
    }

    public Booking createBooking(Customer customer, Vehicle vehicle, int rentalDays) throws Exception {
        if (rentalDays <= 0) {
            throw new Exception("Booking Creation Failed: Rental duration must be at least 1 day.");
        }
        LocalDate startDate = LocalDate.now();
        LocalDate endDate = startDate.plusDays(rentalDays);
        return createBooking(customer, vehicle, startDate, endDate);
    }

    public Booking createBooking(Customer customer, Vehicle vehicle,
                                 LocalDate startDate, LocalDate endDate) throws Exception {
        if (customer == null || customer.getUserId() == null || customer.getUserId().trim().isEmpty()) {
            throw new Exception("Booking Creation Failed: Valid customer login is required.");
        }

        if (vehicle == null || vehicle.getVehicleId() == null || vehicle.getVehicleId().trim().isEmpty()) {
            throw new Exception("Booking Creation Failed: Vehicle cannot be null.");
        }

        try {
            validateBookingDates(startDate, endDate);
        } catch (IllegalArgumentException e) {
            throw new Exception("Booking Creation Failed: " + e.getMessage(), e);
        }

        int rentalDays = calculateRentalDays(startDate, endDate);
        String bookingId = "BK-" + UUID.randomUUID().toString()
                .substring(0, 8).toUpperCase();

        String lockVehicleSql = "SELECT vehicle_id, price_per_day, availability_status "
                + "FROM vehicles WHERE UPPER(vehicle_id) = UPPER(?) FOR UPDATE";

        String overlapSql = "SELECT COUNT(*) FROM bookings "
                + "WHERE UPPER(vehicle_id) = UPPER(?) "
                + "AND booking_status IN ('CONFIRMED', 'PENDING') "
                + "AND start_date < ? AND end_date > ?";

        String updateVehicleSql = "UPDATE vehicles SET availability_status = 'RENTED' "
                + "WHERE vehicle_id = ? AND availability_status <> 'MAINTENANCE'";

        String insertBookingSql = "INSERT INTO bookings "
                + "(booking_id, user_id, vehicle_id, start_date, end_date, "
                + "rental_days, total_amount, booking_status) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, 'CONFIRMED')";

        BigDecimal dbPricePerDay;
        BigDecimal totalAmount;
        String dbVehicleId;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                String currentStatus;
                try (PreparedStatement lockStatement = connection.prepareStatement(lockVehicleSql)) {
                    lockStatement.setString(1, vehicle.getVehicleId().trim());

                    try (ResultSet resultSet = lockStatement.executeQuery()) {
                        if (!resultSet.next()) {
                            throw new SQLException("Vehicle '" + vehicle.getVehicleId() + "' was not found.");
                        }
                        dbVehicleId = resultSet.getString("vehicle_id");
                        dbPricePerDay = resultSet.getBigDecimal("price_per_day");
                        currentStatus = resultSet.getString("availability_status");
                    }
                }

                if (!isStatusAvailable(currentStatus)) {
                    throw new IllegalStateException(UNAVAILABLE_BOOKING_MESSAGE);
                }

                try (PreparedStatement overlapStatement = connection.prepareStatement(overlapSql)) {
                    overlapStatement.setString(1, dbVehicleId);
                    overlapStatement.setDate(2, Date.valueOf(endDate));
                    overlapStatement.setDate(3, Date.valueOf(startDate));

                    try (ResultSet overlapRs = overlapStatement.executeQuery()) {
                        if (overlapRs.next() && overlapRs.getInt(1) > 0) {
                            throw new SQLException("Vehicle '" + dbVehicleId
                                    + "' is already booked for overlapping dates ("
                                    + startDate + " to " + endDate + ").");
                        }
                    }
                }

                totalAmount = calculateTotalAmount(dbPricePerDay, rentalDays);

                try (PreparedStatement insertStatement = connection.prepareStatement(insertBookingSql)) {
                    insertStatement.setString(1, bookingId);
                    insertStatement.setString(2, customer.getUserId().trim());
                    insertStatement.setString(3, dbVehicleId);
                    insertStatement.setDate(4, Date.valueOf(startDate));
                    insertStatement.setDate(5, Date.valueOf(endDate));
                    insertStatement.setInt(6, rentalDays);
                    insertStatement.setBigDecimal(7, totalAmount);

                    insertStatement.executeUpdate();
                }

                LocalDate today = LocalDate.now();
                if (!startDate.isAfter(today) && endDate.isAfter(today)) {
                    try (PreparedStatement updateStatement = connection.prepareStatement(updateVehicleSql)) {
                        updateStatement.setString(1, dbVehicleId);
                        updateStatement.executeUpdate();
                    }
                }

                connection.commit();

            } catch (Exception e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }

        } catch (SQLException e) {
            throw new Exception("Booking could not be saved: " + e.getMessage(), e);
        }

        vehicle.setPricePerDay(dbPricePerDay.doubleValue());
        if (!startDate.isAfter(LocalDate.now()) && endDate.isAfter(LocalDate.now())) {
            vehicle.bookVehicle();
        }

        Booking booking = new Booking(bookingId, customer, vehicle, startDate, endDate);
        booking.setTotalAmountDecimal(totalAmount);
        booking.setBookingDate(new Timestamp(System.currentTimeMillis()));

        System.out.println("[BookingService] Booking successfully created! Booking ID: "
                + booking.getBookingId());

        return booking;
    }

    public boolean cancelBooking(String bookingId) throws Exception {
        if (bookingId == null || bookingId.trim().isEmpty()) {
            throw new Exception("Cancellation Failed: Booking ID cannot be empty.");
        }

        String cleanId = bookingId.trim();

        String findSql = "SELECT booking_id, vehicle_id, booking_status FROM bookings "
                + "WHERE UPPER(booking_id) = UPPER(?) FOR UPDATE";

        String cancelSql = "UPDATE bookings SET booking_status = 'CANCELLED' "
                + "WHERE booking_id = ? AND booking_status IN ('CONFIRMED', 'PENDING')";

        String otherActiveSql = "SELECT COUNT(*) FROM bookings "
                + "WHERE vehicle_id = ? AND booking_id <> ? AND booking_status IN ('CONFIRMED', 'PENDING')";

        String vehicleStatusSql = "SELECT availability_status FROM vehicles WHERE vehicle_id = ? FOR UPDATE";

        String vehicleSql = "UPDATE vehicles SET availability_status = 'AVAILABLE' "
                + "WHERE vehicle_id = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                String actualBookingId;
                String vehicleId;
                String status;

                try (PreparedStatement findStatement = connection.prepareStatement(findSql)) {
                    findStatement.setString(1, cleanId);

                    try (ResultSet resultSet = findStatement.executeQuery()) {
                        if (!resultSet.next()) {
                            throw new SQLException("Booking '" + cleanId + "' was not found.");
                        }

                        actualBookingId = resultSet.getString("booking_id");
                        vehicleId = resultSet.getString("vehicle_id");
                        status = resultSet.getString("booking_status");
                    }
                }

                if ("CANCELLED".equalsIgnoreCase(status)) {
                    throw new SQLException("This booking is already cancelled.");
                }

                if ("COMPLETED".equalsIgnoreCase(status)) {
                    throw new SQLException("Completed bookings are not eligible for cancellation.");
                }

                if (!"CONFIRMED".equalsIgnoreCase(status) && !"PENDING".equalsIgnoreCase(status)) {
                    throw new SQLException("Booking status '" + status + "' cannot be cancelled.");
                }

                try (PreparedStatement cancelStatement = connection.prepareStatement(cancelSql)) {
                    cancelStatement.setString(1, actualBookingId);

                    if (cancelStatement.executeUpdate() != 1) {
                        throw new SQLException("Booking cancellation could not be completed.");
                    }
                }

                int otherActiveCount = 0;
                try (PreparedStatement activeStatement = connection.prepareStatement(otherActiveSql)) {
                    activeStatement.setString(1, vehicleId);
                    activeStatement.setString(2, actualBookingId);

                    try (ResultSet activeRs = activeStatement.executeQuery()) {
                        if (activeRs.next()) {
                            otherActiveCount = activeRs.getInt(1);
                        }
                    }
                }

                String currentVehicleStatus = null;
                try (PreparedStatement statusStatement = connection.prepareStatement(vehicleStatusSql)) {
                    statusStatement.setString(1, vehicleId);

                    try (ResultSet statusRs = statusStatement.executeQuery()) {
                        if (statusRs.next()) {
                            currentVehicleStatus = statusRs.getString("availability_status");
                        }
                    }
                }

                if (otherActiveCount == 0 && !"MAINTENANCE".equalsIgnoreCase(currentVehicleStatus)) {
                    try (PreparedStatement vehicleStatement = connection.prepareStatement(vehicleSql)) {
                        vehicleStatement.setString(1, vehicleId);
                        vehicleStatement.executeUpdate();
                    }
                }

                connection.commit();
                cleanId = actualBookingId;

            } catch (Exception e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }

        } catch (SQLException e) {
            throw new Exception("Cancellation failed: " + e.getMessage(), e);
        }

        System.out.println("[BookingService] Booking " + cleanId + " cancelled.");
        return true;
    }

    public boolean cancelBooking(User actor, String bookingId) throws Exception {
        if (actor == null) {
            throw new SecurityException("Access Denied: Authentication is required to cancel a booking.");
        }
        if (!(actor instanceof com.rentiq.model.Admin)) {
            Booking booking = getBookingById(bookingId);
            if (booking != null && booking.getCustomer() != null
                    && !booking.getCustomer().getUserId().equalsIgnoreCase(actor.getUserId())) {
                throw new SecurityException("Access Denied: Customers can only cancel their own bookings.");
            }
        }
        return cancelBooking(bookingId);
    }

    public List<Booking> getAllBookings(User actor) throws SQLException {
        UserService.requireAdmin(actor);
        return getAllBookings();
    }

    public List<Booking> getAllBookings() throws SQLException {
        List<Booking> bookings = new ArrayList<>();
        String sql = bookingSelectSql() + " ORDER BY b.created_at DESC, b.booking_id DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                bookings.add(mapResultSetToBooking(resultSet));
            }
        }

        return bookings;
    }

    public Booking getBookingById(String bookingId) throws SQLException {
        if (bookingId == null || bookingId.trim().isEmpty()) {
            return null;
        }

        String sql = bookingSelectSql() + " WHERE UPPER(b.booking_id) = UPPER(?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, bookingId.trim());

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapResultSetToBooking(resultSet);
                }
            }
        }

        return null;
    }

    public List<Booking> getBookingsByCustomer(User actor, String customerQuery) throws SQLException {
        UserService.requireAdmin(actor);
        return getBookingsByCustomer(customerQuery);
    }

    public List<Booking> getBookingsByCustomer(String customerQuery) throws SQLException {
        if (customerQuery == null || customerQuery.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<Booking> bookings = new ArrayList<>();
        String clean = customerQuery.trim();
        String likePattern = "%" + clean.toLowerCase() + "%";
        String sql = bookingSelectSql()
                + " WHERE UPPER(u.user_id) = UPPER(?) OR LOWER(u.name) LIKE ? OR LOWER(u.email) LIKE ? "
                + "ORDER BY b.created_at DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, clean);
            statement.setString(2, likePattern);
            statement.setString(3, likePattern);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    bookings.add(mapResultSetToBooking(resultSet));
                }
            }
        }

        return bookings;
    }

    public List<Booking> getBookingsByVehicle(User actor, String vehicleId) throws SQLException {
        UserService.requireAdmin(actor);
        return getBookingsByVehicle(vehicleId);
    }

    public List<Booking> getBookingsByVehicle(String vehicleId) throws SQLException {
        if (vehicleId == null || vehicleId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<Booking> bookings = new ArrayList<>();
        String sql = bookingSelectSql()
                + " WHERE UPPER(b.vehicle_id) = UPPER(?) ORDER BY b.created_at DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, vehicleId.trim());

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    bookings.add(mapResultSetToBooking(resultSet));
                }
            }
        }

        return bookings;
    }

    public List<Booking> getBookingsByCustomerId(String customerId) {
        if (customerId == null || customerId.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<Booking> bookings = new ArrayList<>();
        String sql = bookingSelectSql() + " WHERE b.user_id = ? ORDER BY b.created_at DESC";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, customerId.trim());

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    bookings.add(mapResultSetToBooking(resultSet));
                }
            }

        } catch (SQLException e) {
            System.out.println("[Database Error] Unable to retrieve customer bookings: " + e.getMessage());
        }

        return bookings;
    }

    private String bookingSelectSql() {
        return "SELECT b.booking_id, b.user_id, b.vehicle_id, b.start_date, b.end_date, "
                + "b.rental_days, b.total_amount, b.booking_status, b.created_at, "
                + "u.name AS customer_name, u.email AS customer_email, "
                + "u.phone AS customer_phone, u.driving_license_number, "
                + "v.name AS vehicle_name, v.vehicle_type, v.brand, v.model, v.category, "
                + "v.registration_number, v.price_per_day, v.rating, "
                + "v.availability_status, v.seating_capacity, v.fuel_type, "
                + "v.engine_capacity_cc, v.helmet_included "
                + "FROM bookings b "
                + "JOIN users u ON b.user_id = u.user_id "
                + "JOIN vehicles v ON b.vehicle_id = v.vehicle_id";
    }

    private Booking mapResultSetToBooking(ResultSet resultSet) throws SQLException {
        Customer customer = new Customer(
                resultSet.getString("user_id"),
                resultSet.getString("customer_name"),
                resultSet.getString("customer_email"),
                resultSet.getString("customer_phone"),
                resultSet.getString("driving_license_number")
        );

        String vehicleId = resultSet.getString("vehicle_id");
        String vehicleName = resultSet.getString("vehicle_name");
        String vehicleType = resultSet.getString("vehicle_type");
        String brand = resultSet.getString("brand");
        String model = resultSet.getString("model");
        String registrationNumber = resultSet.getString("registration_number");
        double pricePerDay = resultSet.getDouble("price_per_day");
        double rating = resultSet.getDouble("rating");
        String availabilityStatus = resultSet.getString("availability_status");
        boolean available = "AVAILABLE".equalsIgnoreCase(availabilityStatus);

        Vehicle vehicle;

        if ("Bike".equalsIgnoreCase(vehicleType)) {
            vehicle = new Bike(
                    vehicleId,
                    brand,
                    model,
                    registrationNumber,
                    pricePerDay,
                    available,
                    resultSet.getInt("engine_capacity_cc"),
                    resultSet.getBoolean("helmet_included"),
                    rating
            );
        } else {
            vehicle = new Car(
                    vehicleId,
                    brand,
                    model,
                    registrationNumber,
                    pricePerDay,
                    available,
                    resultSet.getInt("seating_capacity"),
                    resultSet.getString("fuel_type"),
                    rating
            );
        }

        vehicle.setName(vehicleName);
        vehicle.setAvailabilityStatus(availabilityStatus);

        Booking booking = new Booking(
                resultSet.getString("booking_id"),
                customer,
                vehicle,
                resultSet.getInt("rental_days")
        );

        Date startSqlDate = resultSet.getDate("start_date");
        Date endSqlDate = resultSet.getDate("end_date");
        if (startSqlDate != null) {
            booking.setStartDate(startSqlDate.toLocalDate());
        }
        if (endSqlDate != null) {
            booking.setEndDate(endSqlDate.toLocalDate());
        }
        booking.setBookingDate(resultSet.getTimestamp("created_at"));
        booking.setTotalAmountDecimal(resultSet.getBigDecimal("total_amount"));
        booking.setBookingStatus(resultSet.getString("booking_status"));

        return booking;
    }

}
