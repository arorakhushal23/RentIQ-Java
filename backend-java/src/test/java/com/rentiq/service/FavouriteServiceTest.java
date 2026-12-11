package com.rentiq.service;

import com.rentiq.database.DatabaseConnection;
import com.rentiq.model.Vehicle;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests for FavouriteService covering JDBC persistence,
 * duplicate prevention, validation, and customer ownership enforcement.
 */
public class FavouriteServiceTest {

    private static final String CUSTOMER_1_ID = "TEST_FAV_U1";
    private static final String CUSTOMER_2_ID = "TEST_FAV_U2";
    private static final String ADMIN_ID = "TEST_FAV_A1";
    private static final String VEHICLE_1_ID = "TEST_FAV_V1";
    private static final String VEHICLE_2_ID = "TEST_FAV_V2";

    private FavouriteService favouriteService;

    @BeforeAll
    static void setUpDatabaseFixtures() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String insertUserSql = "INSERT INTO users "
                    + "(user_id, name, email, password_hash, phone, role, driving_license_number, department, admin_role) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE name = VALUES(name)";

            try (PreparedStatement ps = conn.prepareStatement(insertUserSql)) {
                ps.setString(1, CUSTOMER_1_ID);
                ps.setString(2, "Test Fav Customer One");
                ps.setString(3, "test.fav.c1@rentiq.local");
                ps.setString(4, "test_hash_1");
                ps.setString(5, "+91 90000 00001");
                ps.setString(6, "CUSTOMER");
                ps.setString(7, "DL-TEST-001");
                ps.setNull(8, java.sql.Types.VARCHAR);
                ps.setNull(9, java.sql.Types.VARCHAR);
                ps.executeUpdate();

                ps.setString(1, CUSTOMER_2_ID);
                ps.setString(2, "Test Fav Customer Two");
                ps.setString(3, "test.fav.c2@rentiq.local");
                ps.setString(4, "test_hash_2");
                ps.setString(5, "+91 90000 00002");
                ps.setString(6, "CUSTOMER");
                ps.setString(7, "DL-TEST-002");
                ps.setNull(8, java.sql.Types.VARCHAR);
                ps.setNull(9, java.sql.Types.VARCHAR);
                ps.executeUpdate();

                ps.setString(1, ADMIN_ID);
                ps.setString(2, "Test Fav Admin");
                ps.setString(3, "test.fav.a1@rentiq.local");
                ps.setString(4, "test_hash_3");
                ps.setString(5, "+91 90000 00003");
                ps.setString(6, "ADMIN");
                ps.setNull(7, java.sql.Types.VARCHAR);
                ps.setString(8, "Testing");
                ps.setString(9, "QA");
                ps.executeUpdate();
            }

            String insertVehicleSql = "INSERT INTO vehicles "
                    + "(vehicle_id, name, vehicle_type, brand, model, category, registration_number, "
                    + "price_per_day, rating, availability_status, seating_capacity, fuel_type, "
                    + "engine_capacity_cc, helmet_included) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE name = VALUES(name)";

            try (PreparedStatement ps = conn.prepareStatement(insertVehicleSql)) {
                ps.setString(1, VEHICLE_1_ID);
                ps.setString(2, "Test Swift Dzire");
                ps.setString(3, "Car");
                ps.setString(4, "Suzuki");
                ps.setString(5, "Dzire");
                ps.setString(6, "Car");
                ps.setString(7, "TS-FAV-001");
                ps.setDouble(8, 2500.00);
                ps.setDouble(9, 4.50);
                ps.setString(10, "AVAILABLE");
                ps.setInt(11, 5);
                ps.setString(12, "Petrol");
                ps.setNull(13, java.sql.Types.INTEGER);
                ps.setNull(14, java.sql.Types.BOOLEAN);
                ps.executeUpdate();

                ps.setString(1, VEHICLE_2_ID);
                ps.setString(2, "Test Royal Enfield");
                ps.setString(3, "Bike");
                ps.setString(4, "Royal Enfield");
                ps.setString(5, "Classic 350");
                ps.setString(6, "Bike");
                ps.setString(7, "TS-FAV-002");
                ps.setDouble(8, 1200.00);
                ps.setDouble(9, 4.80);
                ps.setString(10, "RENTED");
                ps.setNull(11, java.sql.Types.INTEGER);
                ps.setNull(12, java.sql.Types.VARCHAR);
                ps.setInt(13, 349);
                ps.setBoolean(14, true);
                ps.executeUpdate();
            }
        }
    }

    @BeforeEach
    void setUp() throws SQLException {
        favouriteService = new FavouriteService();
        cleanFavouriteRows();
    }

    @AfterAll
    static void tearDownDatabaseFixtures() throws SQLException {
        cleanFavouriteRows();
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM vehicles WHERE vehicle_id IN (?, ?)")) {
                ps.setString(1, VEHICLE_1_ID);
                ps.setString(2, VEHICLE_2_ID);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "DELETE FROM users WHERE user_id IN (?, ?, ?)")) {
                ps.setString(1, CUSTOMER_1_ID);
                ps.setString(2, CUSTOMER_2_ID);
                ps.setString(3, ADMIN_ID);
                ps.executeUpdate();
            }
        }
    }

    private static void cleanFavouriteRows() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "DELETE FROM favourite_vehicles WHERE user_id IN (?, ?)")) {
            ps.setString(1, CUSTOMER_1_ID);
            ps.setString(2, CUSTOMER_2_ID);
            ps.executeUpdate();
        }
    }

    @Test
    void testAddFavouriteSuccess() throws SQLException {
        String message = favouriteService.addFavourite(CUSTOMER_1_ID, VEHICLE_1_ID);

        assertTrue(message.startsWith("[Success]"), "Expected success message but got: " + message);
        assertTrue(favouriteService.isFavourite(CUSTOMER_1_ID, VEHICLE_1_ID));
    }

    @Test
    void testPreventDuplicateFavourite() throws SQLException {
        String first = favouriteService.addFavourite(CUSTOMER_1_ID, VEHICLE_1_ID);
        String second = favouriteService.addFavourite(CUSTOMER_1_ID, VEHICLE_1_ID);

        assertTrue(first.startsWith("[Success]"));
        assertTrue(second.startsWith("[Already Favourited]"), "Expected duplicate warning but got: " + second);

        List<Vehicle> favourites = favouriteService.getFavourites(CUSTOMER_1_ID);
        assertEquals(1, favourites.size(), "Duplicate favourite should not create a second row");
    }

    @Test
    void testViewFavourites() throws SQLException {
        favouriteService.addFavourite(CUSTOMER_1_ID, VEHICLE_1_ID);
        favouriteService.addFavourite(CUSTOMER_1_ID, VEHICLE_2_ID);

        List<Vehicle> favourites = favouriteService.getFavourites(CUSTOMER_1_ID);
        assertEquals(2, favourites.size());
        assertTrue(favourites.stream().anyMatch(v -> VEHICLE_1_ID.equals(v.getVehicleId())));
        assertTrue(favourites.stream().anyMatch(v -> VEHICLE_2_ID.equals(v.getVehicleId())));
    }

    @Test
    void testRemoveFavouriteSuccess() throws SQLException {
        favouriteService.addFavourite(CUSTOMER_1_ID, VEHICLE_1_ID);
        assertTrue(favouriteService.isFavourite(CUSTOMER_1_ID, VEHICLE_1_ID));

        String message = favouriteService.removeFavourite(CUSTOMER_1_ID, VEHICLE_1_ID);

        assertTrue(message.startsWith("[Success]"), "Expected success message but got: " + message);
        assertFalse(favouriteService.isFavourite(CUSTOMER_1_ID, VEHICLE_1_ID));
        assertTrue(favouriteService.getFavourites(CUSTOMER_1_ID).isEmpty());
    }

    @Test
    void testRemoveNonExistentFavourite() throws SQLException {
        String message = favouriteService.removeFavourite(CUSTOMER_1_ID, VEHICLE_1_ID);

        assertTrue(message.startsWith("[Not Found]"), "Expected not found message but got: " + message);
        assertFalse(favouriteService.isFavourite(CUSTOMER_1_ID, VEHICLE_1_ID));
    }

    @Test
    void testCustomerCannotRemoveAnotherCustomersFavourite() throws SQLException {
        favouriteService.addFavourite(CUSTOMER_1_ID, VEHICLE_1_ID);
        assertTrue(favouriteService.isFavourite(CUSTOMER_1_ID, VEHICLE_1_ID));

        String result = favouriteService.removeFavourite(CUSTOMER_2_ID, VEHICLE_1_ID);

        assertTrue(result.startsWith("[Not Found]"), "Customer 2 should not remove Customer 1's favourite: " + result);
        assertTrue(favouriteService.isFavourite(CUSTOMER_1_ID, VEHICLE_1_ID),
                "Customer 1's favourite must remain intact");
    }

    @Test
    void testPersistenceAcrossSessions() throws SQLException {
        String addMsg = favouriteService.addFavourite(CUSTOMER_1_ID, VEHICLE_1_ID);
        assertTrue(addMsg.startsWith("[Success]"));

        // Simulate a new session / application restart with a fresh FavouriteService instance
        FavouriteService newSessionService = new FavouriteService();
        assertTrue(newSessionService.isFavourite(CUSTOMER_1_ID, VEHICLE_1_ID));

        List<Vehicle> reloaded = newSessionService.getFavourites(CUSTOMER_1_ID);
        assertEquals(1, reloaded.size());
        assertEquals(VEHICLE_1_ID, reloaded.get(0).getVehicleId());

        // Directly verify row and timestamp in MySQL table
        String sql = "SELECT favourite_id, created_at FROM favourite_vehicles WHERE user_id = ? AND vehicle_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, CUSTOMER_1_ID);
            ps.setString(2, VEHICLE_1_ID);
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next(), "Row must exist in favourite_vehicles table");
                assertTrue(rs.getLong("favourite_id") > 0);
                assertNotNull(rs.getTimestamp("created_at"));
            }
        }
    }

    @Test
    void testValidationForNonExistentCustomerVehicleAndAdmin() throws SQLException {
        String missingUserMsg = favouriteService.addFavourite("UNKNOWN_USER_999", VEHICLE_1_ID);
        assertTrue(missingUserMsg.startsWith("[Error]"));

        String missingVehicleMsg = favouriteService.addFavourite(CUSTOMER_1_ID, "UNKNOWN_VEH_999");
        assertTrue(missingVehicleMsg.startsWith("[Error]"));

        String adminMsg = favouriteService.addFavourite(ADMIN_ID, VEHICLE_1_ID);
        assertTrue(adminMsg.startsWith("[Access Denied]"));
    }
}
