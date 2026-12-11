package com.rentiq.ui;

import com.rentiq.model.Admin;
import com.rentiq.model.Bike;
import com.rentiq.model.Booking;
import com.rentiq.model.Car;
import com.rentiq.model.Customer;
import com.rentiq.model.User;
import com.rentiq.model.Vehicle;
import com.rentiq.service.BookingService;
import com.rentiq.service.FavouriteService;
import com.rentiq.service.UserService;
import com.rentiq.service.VehicleService;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ConsoleApp {
    private final UserService userService;
    private final VehicleService vehicleService;
    private final BookingService bookingService;
    private final FavouriteService favouriteService;
    private final Scanner scanner;
    private User currentUser;

    public ConsoleApp(UserService userService, VehicleService vehicleService,
                      BookingService bookingService, Scanner scanner) {
        this(userService, vehicleService, bookingService, new FavouriteService(), scanner);
    }

    public ConsoleApp(UserService userService, VehicleService vehicleService,
                      BookingService bookingService, FavouriteService favouriteService,
                      Scanner scanner) {
        this.userService = userService;
        this.vehicleService = vehicleService;
        this.bookingService = bookingService;
        this.favouriteService = (favouriteService != null) ? favouriteService : new FavouriteService();
        this.scanner = scanner;
        this.currentUser = null;
    }

    public void start() {
        System.out.println("=======================================================");
        System.out.println("   Welcome to RentIQ - Vehicle Rental Console System   ");
        System.out.println("=======================================================\n");

        boolean running = true;
        try {
            while (running) {
                displayMainMenu();
                int choice = readInt("Enter your choice (1-16): ", 1, 16);

                switch (choice) {
                    case 1:
                        handleAdminLogin();
                        break;
                    case 2:
                        if (currentUser instanceof Customer) {
                            System.out.println("\n[Access Denied] Customers cannot register administrator accounts.\n");
                        } else {
                            handleRegisterAdmin();
                        }
                        break;
                    case 3:
                        if (!(currentUser instanceof Admin)) {
                            System.out.println("\n[Access Denied] Administrator login is required to view database statistics.\n");
                        } else {
                            handleViewDatabaseStatistics();
                        }
                        break;
                    case 4:
                        handleRegisterCustomer();
                        break;
                    case 5:
                        handleAccountOrLogin();
                        break;
                    case 6:
                        handleViewVehicles();
                        break;
                    case 7:
                        handleSearchVehicles();
                        break;
                    case 8:
                        handleCompareVehicles();
                        break;
                    case 9:
                        handleBookVehicle();
                        break;
                    case 10:
                        handleViewMyBookings();
                        break;
                    case 11:
                        handleCancelBooking();
                        break;
                    case 12:
                        handleRecentlyViewedVehicles();
                        break;
                    case 13:
                        handleAddFavouriteVehicle();
                        break;
                    case 14:
                        handleViewFavouriteVehicles();
                        break;
                    case 15:
                        handleRemoveFavouriteVehicle();
                        break;
                    case 16:
                        System.out.println("\n[Console] Thank you for using RentIQ Vehicle Rental System. Goodbye!");
                        running = false;
                        break;
                    default:
                        System.out.println("[Error] Invalid option.");
                        break;
                }
            }
        } catch (IllegalStateException e) {
            System.out.println("\n[Console] Input stream closed. Exiting RentIQ.");
        }
    }

    private void displayMainMenu() {
        System.out.println("----------------------------------------------------");
        System.out.println("                 RENTIQ MAIN MENU                   ");
        System.out.println("----------------------------------------------------");

        if (currentUser != null) {
            String roleText;

            if (currentUser instanceof Customer) {
                roleText = "CUSTOMER";
            } else {
                roleText = "ADMIN";
            }

            System.out.printf("  Current Session: %s (%s, ID: %s)\n",
                    currentUser.getName(), roleText, currentUser.getUserId());
        } else {
            System.out.println("  Current Session: Guest (Options available for all users)");
        }

        System.out.println("----------------------------------------------------");
        System.out.println(" 1. Admin Login");
        System.out.println(" 2. Register Admin");
        System.out.println(" 3. Database Statistics");
        System.out.println(" 4. Register Customer");

        if (currentUser != null) {
            System.out.printf(" 5. Manage Account / Logout (%s)\n", currentUser.getName());
        } else {
            System.out.println(" 5. Login");
        }

        System.out.println(" 6. View All Vehicles");
        System.out.println(" 7. Search Vehicles");
        System.out.println(" 8. Compare Vehicles");
        System.out.println(" 9. Book Vehicle");
        System.out.println("10. View My Bookings");
        System.out.println("11. Cancel Booking");
        System.out.println("12. Recently Viewed Vehicles");
        System.out.println("13. Add Vehicle to Favourites");
        System.out.println("14. View Favourite Vehicles");
        System.out.println("15. Remove Vehicle from Favourites");
        System.out.println("16. Exit");
        System.out.println("----------------------------------------------------");
    }

    private void handleRegisterCustomer() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("           4. CUSTOMER REGISTRATION                 ");
        System.out.println("----------------------------------------------------");

        System.out.print("Enter Full Name: ");
        String name = readLine();

        System.out.print("Enter Email Address (e.g. user@example.com): ");
        String email = readLine();

        System.out.print("Enter Phone Number (10-digit Indian mobile, e.g. +91 98765 43210): ");
        String phone = readLine();

        System.out.print("Enter Password: ");
        String password = readLine();

        System.out.print("Enter Driving License Number (e.g. DL-12345): ");
        String license = readLine();

        try {
            Customer registered = userService.registerCustomer(
                    name, email, phone, password, license
            );

            System.out.println("\nCustomer registered successfully in MySQL!\n");
            System.out.println("Customer ID   : " + registered.getUserId());
            System.out.println("Name          : " + registered.getName());
            System.out.println("License Number: " + registered.getDrivingLicenseNumber() + "\n");

            System.out.printf("Would you like to log in as %s now? (y/N): ",
                    registered.getName());

            String autoLogin = readLine();

            if ("y".equalsIgnoreCase(autoLogin)) {
                this.currentUser = registered;
                vehicleService.loadRecentlyViewedForUser(registered.getUserId());
                System.out.println("[Session] You are now logged in as "
                        + registered.getName() + ".\n");
            }

        } catch (Exception e) {
            System.out.println("\n[Registration Error] " + e.getMessage() + "\n");
        }
    }

    private void handleRegisterAdmin() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("              ADMIN REGISTRATION                    ");
        System.out.println("----------------------------------------------------");

        System.out.print("Enter Full Name: ");
        String name = readLine();

        System.out.print("Enter Email Address: ");
        String email = readLine();

        System.out.print("Enter Phone Number (10-digit Indian mobile, e.g. +91 98765 43210): ");
        String phone = readLine();

        System.out.print("Enter Password: ");
        String password = readLine();

        System.out.print("Enter Department: ");
        String department = readLine();

        System.out.print("Enter Admin Role: ");
        String adminRole = readLine();

        try {
            Admin admin = userService.registerAdmin(
                    name,
                    email,
                    phone,
                    password,
                    department,
                    adminRole
            );

            System.out.println("\nAdmin registered successfully in MySQL!");
            System.out.println("Admin ID   : " + admin.getUserId());
            System.out.println("Name       : " + admin.getName());
            System.out.println("Email      : " + admin.getEmail());
            System.out.println("Department : " + admin.getDepartment());
            System.out.println("Admin Role : " + admin.getAdminRole());

        } catch (Exception e) {
            System.out.println("\n[Admin Registration Error] " + e.getMessage());
        }
    }

    private void handleAccountOrLogin() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("          5. LOGIN & SESSION MANAGEMENT             ");
        System.out.println("----------------------------------------------------");

        if (currentUser != null) {
            System.out.println("Currently logged in as: "
                    + currentUser.getName() + " (" + currentUser.getEmail() + ")");

            System.out.println("1. Logout");
            System.out.println("2. Switch Account");
            System.out.println("3. Return to Main Menu");

            int opt = readInt("Select option (1-3): ", 1, 3);

            if (opt == 1) {
                System.out.println("[Session] Logged out successfully from "
                        + currentUser.getName() + ".\n");
                currentUser = null;
                vehicleService.clearInMemoryRecentlyViewed();
            } else if (opt == 2) {
                currentUser = null;
                vehicleService.clearInMemoryRecentlyViewed();
                performLogin(false);
            }

        } else {
            performLogin(false);
        }
    }

    private void handleAdminLogin() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("                 1. ADMIN LOGIN                     ");
        System.out.println("----------------------------------------------------");

        if (currentUser instanceof Admin) {
            handleAdminDashboard();
            return;
        }
        if (currentUser instanceof Customer) {
            System.out.println("[Access Denied] Customer accounts cannot access the Admin Dashboard. Please logout first.\n");
            return;
        }

        performLogin(true);
    }

    private void performLogin(boolean adminOnly) {
        System.out.print("Enter Email Address: ");
        String email = readLine();

        try {
            UserService.validateEmailFormat(email);
        } catch (Exception e) {
            System.out.println("\n[Validation Error] " + e.getMessage() + "\n");
            return;
        }

        System.out.print("Enter Password: ");
        String password = readLine();
        if (password.isEmpty()) {
            System.out.println("\n[Validation Error] Password cannot be empty.\n");
            return;
        }

        try {
            User user = adminOnly
                    ? userService.authenticateAdmin(email, password)
                    : userService.authenticate(email, password);

            if (user == null) {
                System.out.println("\n[Login Failed] Invalid "
                        + (adminOnly ? "administrator " : "")
                        + "email or password. Please verify credentials.\n");
                return;
            }

            currentUser = user;
            System.out.println("\n[Success] Login successful! Welcome back, "
                    + user.getName() + ".\n");

            if (user instanceof Admin) {
                ((Admin) user).displayAdminPrivileges();
                handleAdminDashboard();
            } else if (user instanceof Customer) {
                try {
                    vehicleService.loadRecentlyViewedForUser(user.getUserId());
                } catch (SQLException e) {
                    System.out.println("[Database Warning] Unable to load recently viewed history: " + e.getMessage());
                }
            }
        } catch (SecurityException e) {
            System.out.println("\n[" + e.getMessage() + "]\n");
        }
    }

    private void handleViewVehicles() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("                6. VEHICLE CATALOG                  ");
        System.out.println("----------------------------------------------------");

        System.out.println("1. View All Fleet Vehicles");
        System.out.println("2. View Available Vehicles Only");
        System.out.println("3. Sort by Price (Low to High)");
        System.out.println("4. Sort by Price (High to Low)");
        System.out.println("5. Sort by Rating (Highest First)");
        System.out.println("6. Sort by Name (Alphabetical)");
        System.out.println("7. Return to Main Menu");

        int choice = readInt("Enter choice (1-7): ", 1, 7);

        switch (choice) {
            case 1:
                List<Vehicle> list = vehicleService.getAllVehicles();
                printVehicleTable("All Fleet Vehicles", list);
                break;

            case 2:
                List<Vehicle> availableVehicles = new ArrayList<>();

                for (Vehicle v : vehicleService.getAllVehicles()) {
                    if (v.isAvailable()) {
                        availableVehicles.add(v);
                    }
                }

                printVehicleTable("Available Vehicles", availableVehicles);
                break;

            case 3:
                vehicleService.displayVehiclesSortedByPriceAsc();
                break;

            case 4:
                vehicleService.displayVehiclesSortedByPriceDesc();
                break;

            case 5:
                vehicleService.displayVehiclesSortedByRatingDesc();
                break;

            case 6:
                vehicleService.displayVehiclesSortedByName();
                break;

            default:
                break;
        }
    }

    private void printVehicleTable(String title, List<Vehicle> list) {
        System.out.println("\n==================== " + title + " (" + list.size() + ") ====================");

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

    private void handleSearchVehicles() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("                7. SEARCH VEHICLES                  ");
        System.out.println("----------------------------------------------------");

        System.out.print("Enter search keyword (Brand, Model, or Car/Bike): ");
        String keyword = readLine();

        List<Vehicle> results = vehicleService.searchVehicles(keyword);

        if (results.isEmpty()) {
            System.out.println("No matching vehicles found for '" + keyword + "'.\n");
        } else {
            printVehicleTable("Search Results for '" + keyword + "'", results);

            String customerId = getCurrentCustomerIdOrNull();
            for (Vehicle v : results) {
                vehicleService.recordRecentlyViewed(customerId, v);
            }
        }
    }

    private void handleCompareVehicles() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("                8. COMPARE VEHICLES                 ");
        System.out.println("----------------------------------------------------");

        System.out.print("Enter First Vehicle ID (e.g. V101): ");
        String id1 = readLine();

        System.out.print("Enter Second Vehicle ID (e.g. V102, B201): ");
        String id2 = readLine();

        vehicleService.compareVehicles(getCurrentCustomerIdOrNull(), id1, id2);
    }

    private void handleBookVehicle() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("                9. BOOK A VEHICLE                   ");
        System.out.println("----------------------------------------------------");

        Customer customerToBook;

        if (currentUser instanceof Customer) {
            Customer c = (Customer) currentUser;

            System.out.printf("Current Customer: %s (ID: %s)\n",
                    c.getName(), c.getUserId());

            System.out.print("Book for this account? (Y/n): ");
            String ans = readLine();

            if (ans.isEmpty() || ans.equalsIgnoreCase("y")) {
                customerToBook = c;
            } else {
                customerToBook = promptForCustomer();
            }

        } else {
            customerToBook = promptForCustomer();
        }

        if (customerToBook == null) {
            return;
        }

        System.out.print("Enter Vehicle ID to book (e.g. V101, B201): ");
        String vehicleId = readLine();

        Vehicle vehicle;
        try {
            vehicle = vehicleService.getVehicleById(vehicleId);
        } catch (SQLException e) {
            System.out.println("[Database Error] Unable to verify vehicle: " + e.getMessage() + "\n");
            return;
        }

        if (vehicle == null) {
            System.out.println("[Error] Vehicle with ID '" + vehicleId + "' does not exist.\n");
            return;
        }

        try {
            bookingService.validateVehicleAvailableForBooking(vehicle.getVehicleId());
        } catch (SQLException e) {
            System.out.println("[Database Error] Unable to verify vehicle availability: " + e.getMessage() + "\n");
            return;
        } catch (Exception e) {
            System.out.println("\n" + e.getMessage() + "\n");
            return;
        }

        vehicleService.recordRecentlyViewed(getCurrentCustomerIdOrNull(), vehicle);

        LocalDate today = LocalDate.now();
        LocalDate startDate;
        while (true) {
            startDate = readLocalDate("Enter Rental Start Date (yyyy-MM-dd): ");
            if (!startDate.isBefore(today)) {
                break;
            }
            System.out.println("[Validation Error] Start date cannot be in the past (" + today + " or later).");
        }

        LocalDate endDate;
        while (true) {
            endDate = readLocalDate("Enter Rental End Date (yyyy-MM-dd, exclusive checkout): ");
            if (endDate.isAfter(startDate)) {
                break;
            }
            System.out.println("[Validation Error] End date must be after start date (" + startDate + ") for at least 1 rental day.");
        }

        try {
            if (!bookingService.isVehicleAvailableForDates(vehicle.getVehicleId(), startDate, endDate)) {
                System.out.println("\n[Unavailable] Vehicle '" + vehicle.getName()
                        + "' [" + vehicle.getVehicleId() + "] is not available from "
                        + startDate + " to " + endDate + " (overlapping active booking exists).\n");
                return;
            }

            BigDecimal ratePerDay = bookingService.getVehiclePriceFromDatabase(vehicle.getVehicleId());
            int days = BookingService.calculateRentalDays(startDate, endDate);
            BigDecimal totalAmount = BookingService.calculateTotalAmount(ratePerDay, days);

            System.out.println("\n================ BOOKING QUOTATION ================");
            System.out.println("Customer       : " + customerToBook.getName()
                    + " [" + customerToBook.getUserId() + "]");
            System.out.println("Vehicle        : " + vehicle.getName()
                    + " [" + vehicle.getVehicleId() + "]");
            System.out.println("Start Date     : " + startDate);
            System.out.println("End Date       : " + endDate + " (Exclusive Checkout)");
            System.out.println("Daily Rate     : " + Vehicle.formatInr(ratePerDay) + " / day");
            System.out.println("Duration       : " + days + " day(s)");
            System.out.println("Total Amount   : " + Vehicle.formatInr(totalAmount));
            System.out.println("===================================================");

            System.out.print("Confirm this booking? (y/N): ");
            String confirm = readLine();

            if ("y".equalsIgnoreCase(confirm)) {
                Booking booking = bookingService.createBooking(customerToBook, vehicle, startDate, endDate);
                vehicleService.loadVehiclesFromDatabase();

                System.out.println("\n[Success] Vehicle booked successfully!");
                booking.displayBookingDetails();
            } else {
                System.out.println("[Cancelled] Booking discarded.\n");
            }

        } catch (Exception e) {
            System.out.println("\n[Booking Error] " + e.getMessage() + "\n");
        }
    }

    private Customer promptForCustomer() {
        System.out.print("Enter Customer User ID: ");
        String uid = readLine();

        User u = userService.findUserById(uid);

        if (u instanceof Customer) {
            return (Customer) u;
        }

        System.out.println("[Error] Customer with ID '" + uid
                + "' not found. Please register first.\n");

        return null;
    }

    private void handleViewMyBookings() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("               10. VIEW BOOKINGS                    ");
        System.out.println("----------------------------------------------------");

        String customerId;

        if (currentUser instanceof Customer) {
            Customer c = (Customer) currentUser;
            customerId = c.getUserId();

            System.out.println("Showing booking history for logged-in customer: "
                    + c.getName() + " [" + customerId + "]");

        } else {
            System.out.print("Enter Customer User ID to lookup: ");
            customerId = readLine();
        }

        List<Booking> list = bookingService.getBookingsByCustomerId(customerId);

        if (list.isEmpty()) {
            System.out.println("No booking records found for customer ID: "
                    + customerId + "\n");
        } else {
            System.out.println("\n========== Booking History (" + list.size() + ") ==========");

            for (Booking b : list) {
                b.displayBookingDetails();
            }

            System.out.println("====================================================\n");
        }
    }

    private void handleCancelBooking() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("               11. CANCEL A BOOKING                  ");
        System.out.println("----------------------------------------------------");

        String bookingId = readNonEmptyLine("Enter Booking ID to cancel (e.g. BK-1001): ");

        try {
            Booking booking = bookingService.getBookingById(bookingId);
            if (booking == null) {
                System.out.println("[Not Found] No booking found with ID '" + bookingId + "'.\n");
                return;
            }

            if (currentUser instanceof Customer
                    && booking.getCustomer() != null
                    && !booking.getCustomer().getUserId().equalsIgnoreCase(currentUser.getUserId())) {
                System.out.println("[Access Denied] You can only cancel your own bookings.\n");
                return;
            }

            booking.displayBookingDetails();

            String status = booking.getBookingStatus();
            if (!"CONFIRMED".equalsIgnoreCase(status) && !"PENDING".equalsIgnoreCase(status)) {
                System.out.println("[Cancellation Blocked] Booking with status '" + status
                        + "' cannot be cancelled.\n");
                return;
            }

            if (!readYesNo("Confirm cancellation of booking " + booking.getBookingId() + "? (y/N): ", false)) {
                System.out.println("[Cancelled] Booking cancellation aborted.\n");
                return;
            }

            boolean success = bookingService.cancelBooking(currentUser, booking.getBookingId());

            if (success) {
                System.out.println("\n[Success] Booking " + booking.getBookingId() + " has been cancelled.");
                vehicleService.loadVehiclesFromDatabase();
            }

        } catch (Exception e) {
            System.out.println("\n[Cancellation Error] " + e.getMessage() + "\n");
        }
    }

    private void handleRecentlyViewedVehicles() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("           12. RECENTLY VIEWED VEHICLES              ");
        System.out.println("----------------------------------------------------");

        List<Vehicle> recent;
        if (currentUser instanceof Customer) {
            try {
                recent = vehicleService.getRecentlyViewedVehicles(currentUser.getUserId());
            } catch (SQLException e) {
                System.out.println("[Database Error] Unable to load recently viewed vehicles: " + e.getMessage() + "\n");
                return;
            }
        } else {
            recent = vehicleService.getRecentlyViewedVehicles();
        }

        if (recent.isEmpty()) {
            System.out.println("No vehicles viewed recently.\n");
        } else {
            printVehicleTable("Recently Viewed Vehicles", recent);
        }
    }

    private String getCurrentCustomerIdOrNull() {
        if (currentUser instanceof Customer) {
            return currentUser.getUserId();
        }
        return null;
    }

    private Customer ensureCustomerForFavourites() {
        if (currentUser == null) {
            System.out.println("\n[Login Required] Please login as a customer (Option 5) or register (Option 4) to manage favourite vehicles.\n");
            return null;
        }
        if (!(currentUser instanceof Customer)) {
            System.out.println("\n[Access Denied] Favourite vehicles are only available for customer accounts.\n");
            return null;
        }
        return (Customer) currentUser;
    }

    private void handleAddFavouriteVehicle() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("           13. ADD VEHICLE TO FAVOURITES            ");
        System.out.println("----------------------------------------------------");

        Customer customer = ensureCustomerForFavourites();
        if (customer == null) {
            return;
        }

        System.out.print("Enter Vehicle ID to add to favourites (e.g. V101, B201): ");
        String vehicleId = readLine();
        if (vehicleId.isEmpty()) {
            System.out.println("\n[Validation Error] Vehicle ID cannot be empty.\n");
            return;
        }

        String result = favouriteService.addFavourite(customer.getUserId(), vehicleId);
        System.out.println("\n" + result + "\n");
    }

    private void handleViewFavouriteVehicles() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("            14. VIEW FAVOURITE VEHICLES             ");
        System.out.println("----------------------------------------------------");

        Customer customer = ensureCustomerForFavourites();
        if (customer == null) {
            return;
        }

        try {
            List<Vehicle> favourites = favouriteService.getFavourites(customer.getUserId());
            if (favourites.isEmpty()) {
                System.out.println("You have no favourite vehicles saved yet. Use Option 13 to add one!\n");
            } else {
                printVehicleTable("Favourite Vehicles (" + customer.getName() + ")", favourites);
            }
        } catch (SQLException e) {
            System.out.println("[Database Error] Unable to load favourite vehicles: " + e.getMessage() + "\n");
        }
    }

    private void handleRemoveFavouriteVehicle() {
        System.out.println("\n----------------------------------------------------");
        System.out.println("          15. REMOVE VEHICLE FROM FAVOURITES        ");
        System.out.println("----------------------------------------------------");

        Customer customer = ensureCustomerForFavourites();
        if (customer == null) {
            return;
        }

        try {
            List<Vehicle> favourites = favouriteService.getFavourites(customer.getUserId());
            if (favourites.isEmpty()) {
                System.out.println("You have no favourite vehicles to remove.\n");
                return;
            }
            printVehicleTable("Your Favourite Vehicles", favourites);
        } catch (SQLException e) {
            System.out.println("[Database Error] Unable to load favourite vehicles: " + e.getMessage() + "\n");
            return;
        }

        System.out.print("Enter Vehicle ID to remove from favourites: ");
        String vehicleId = readLine();
        if (vehicleId.isEmpty()) {
            System.out.println("\n[Validation Error] Vehicle ID cannot be empty.\n");
            return;
        }

        String result = favouriteService.removeFavourite(customer.getUserId(), vehicleId);
        System.out.println("\n" + result + "\n");
    }

    private boolean ensureAdminSession() {
        if (currentUser instanceof Admin) {
            return true;
        }
        System.out.println("\n[Access Denied] Administrator login is required to perform this action.\n");
        return false;
    }

    private void handleAdminDashboard() {
        if (!ensureAdminSession()) {
            return;
        }

        boolean inDashboard = true;
        while (inDashboard && currentUser instanceof Admin) {
            Admin admin = (Admin) currentUser;
            System.out.println("\n====================================================");
            System.out.println("               RENTIQ ADMIN DASHBOARD               ");
            System.out.println("====================================================");
            System.out.printf("  Logged in: %s (%s | %s)\n",
                    admin.getName(), admin.getAdminRole(), admin.getDepartment());
            System.out.println("----------------------------------------------------");
            System.out.println(" 1. Manage Vehicles");
            System.out.println(" 2. View All Customers");
            System.out.println(" 3. View All Bookings");
            System.out.println(" 4. Manage Bookings");
            System.out.println(" 5. View Database Statistics");
            System.out.println(" 6. Logout");
            System.out.println("----------------------------------------------------");

            int choice = readInt("Enter your choice (1-6): ", 1, 6);
            switch (choice) {
                case 1:
                    handleManageVehiclesMenu();
                    break;
                case 2:
                    handleAdminCustomersMenu();
                    break;
                case 3:
                    handleAdminViewAllBookings();
                    break;
                case 4:
                    handleAdminManageBookingsMenu();
                    break;
                case 5:
                    handleViewDatabaseStatistics();
                    break;
                case 6:
                    System.out.println("\n[Session] Admin " + admin.getName() + " logged out.\n");
                    currentUser = null;
                    vehicleService.clearInMemoryRecentlyViewed();
                    inDashboard = false;
                    break;
                default:
                    System.out.println("[Error] Invalid option.");
                    break;
            }
        }
    }

    private void handleViewDatabaseStatistics() {
        try {
            userService.displayDatabaseStatistics();
        } catch (Exception e) {
            System.out.println("[Database Error] Unable to fetch statistics: " + e.getMessage());
        }
    }

    private void handleManageVehiclesMenu() {
        if (!ensureAdminSession()) {
            return;
        }

        boolean back = false;
        while (!back) {
            System.out.println("\n----------------------------------------------------");
            System.out.println("              ADMIN: MANAGE VEHICLES                ");
            System.out.println("----------------------------------------------------");
            System.out.println(" 1. Add Vehicle");
            System.out.println(" 2. View All Vehicles");
            System.out.println(" 3. Update Vehicle");
            System.out.println(" 4. Delete Vehicle");
            System.out.println(" 5. Manage Vehicle Availability");
            System.out.println(" 6. Return to Admin Dashboard");
            System.out.println("----------------------------------------------------");

            int choice = readInt("Enter choice (1-6): ", 1, 6);
            switch (choice) {
                case 1:
                    handleAddVehicle();
                    break;
                case 2:
                    handleAdminViewVehicles();
                    break;
                case 3:
                    handleUpdateVehicle();
                    break;
                case 4:
                    handleDeleteVehicle();
                    break;
                case 5:
                    handleVehicleAvailabilityMenu();
                    break;
                case 6:
                    back = true;
                    break;
                default:
                    System.out.println("[Error] Invalid option.");
                    break;
            }
        }
    }

    private void handleAddVehicle() {
        if (!ensureAdminSession()) {
            return;
        }

        System.out.println("\n----------------------------------------------------");
        System.out.println("                  ADD NEW VEHICLE                   ");
        System.out.println("----------------------------------------------------");

        String vehicleId = readNonEmptyLine("Enter Vehicle ID (e.g. V108, B206): ").toUpperCase();
        try {
            if (vehicleService.getVehicleById(vehicleId) != null) {
                System.out.println("[Validation Error] Vehicle ID '" + vehicleId + "' already exists.\n");
                return;
            }
        } catch (SQLException e) {
            System.out.println("[Database Error] Unable to verify Vehicle ID: " + e.getMessage());
            return;
        }

        System.out.println("Select Vehicle Type:");
        System.out.println(" 1. Car");
        System.out.println(" 2. Bike");
        int typeChoice = readInt("Enter type (1-2): ", 1, 2);

        String brand = readNonEmptyLine("Enter Brand (e.g. Honda, Yamaha): ");
        String model = readNonEmptyLine("Enter Model (e.g. Accord, MT-07): ");

        System.out.print("Enter Vehicle Name (press Enter for '" + brand + " " + model + "'): ");
        String customName = readLine();
        String name = customName.isEmpty() ? (brand + " " + model) : customName;

        String registrationNumber = readNonEmptyLine("Enter Registration Number (e.g. HN-08-AC): ").toUpperCase();
        double pricePerDay = readDouble("Enter Price Per Day (Rs.): ", 0.01, 1000000.0);

        System.out.print("Enter Initial Rating (0.0 - 5.0, press Enter for 5.0): ");
        String ratingInput = readLine();
        double rating = 5.0;
        if (!ratingInput.isEmpty()) {
            try {
                rating = Double.parseDouble(ratingInput);
                if (rating < 0.0 || rating > 5.0) {
                    System.out.println("[Validation Error] Rating must be between 0.0 and 5.0.\n");
                    return;
                }
            } catch (NumberFormatException e) {
                System.out.println("[Validation Error] Invalid rating value.\n");
                return;
            }
        }

        Vehicle newVehicle;
        if (typeChoice == 1) {
            String fuelType = readNonEmptyLine("Enter Fuel Type (e.g. Gasoline, Electric, Hybrid, Diesel): ");
            int seatingCapacity = readInt("Enter Seating Capacity (1-50): ", 1, 50);
            newVehicle = new Car(vehicleId, brand, model, registrationNumber,
                    pricePerDay, true, seatingCapacity, fuelType, rating);
        } else {
            int engineCc = readInt("Enter Engine Capacity (cc, 50-3000): ", 50, 3000);
            boolean helmetIncluded = readYesNo("Is Helmet Included? (y/N): ", false);
            newVehicle = new Bike(vehicleId, brand, model, registrationNumber,
                    pricePerDay, true, engineCc, helmetIncluded, rating);
        }
        newVehicle.setName(name);

        System.out.println("Select Initial Availability Status:");
        System.out.println(" 1. AVAILABLE");
        System.out.println(" 2. MAINTENANCE");
        int statusChoice = readInt("Enter status (1-2): ", 1, 2);
        newVehicle.setAvailabilityStatus(statusChoice == 1 ? "AVAILABLE" : "MAINTENANCE");

        try {
            vehicleService.addVehicle(currentUser, newVehicle);
            System.out.println("\n[Success] Vehicle added to MySQL successfully!");
            newVehicle.displayVehicleDetails();
        } catch (Exception e) {
            System.out.println("\n[Add Vehicle Error] " + e.getMessage() + "\n");
        }
    }

    private void handleAdminViewVehicles() {
        if (!ensureAdminSession()) {
            return;
        }
        try {
            List<Vehicle> vehicles = vehicleService.getAllVehiclesFromDatabase();
            printAdminVehicleTable("All Fleet Vehicles (Live from MySQL)", vehicles);
        } catch (SQLException e) {
            System.out.println("[Database Error] Unable to load vehicles: " + e.getMessage());
        }
    }

    private void handleUpdateVehicle() {
        if (!ensureAdminSession()) {
            return;
        }

        System.out.println("\n----------------------------------------------------");
        System.out.println("                   UPDATE VEHICLE                   ");
        System.out.println("----------------------------------------------------");

        String vehicleId = readNonEmptyLine("Enter Vehicle ID to update: ");
        Vehicle vehicle;
        try {
            vehicle = vehicleService.getVehicleById(vehicleId);
        } catch (SQLException e) {
            System.out.println("[Database Error] Unable to search vehicle: " + e.getMessage());
            return;
        }

        if (vehicle == null) {
            System.out.println("[Not Found] No vehicle found with ID '" + vehicleId + "'.\n");
            return;
        }

        System.out.println("\nCurrent Details:");
        vehicle.displayVehicleDetails();
        System.out.println("Press Enter to keep the current value for any field.");

        System.out.print("Vehicle Name [" + vehicle.getName() + "]: ");
        String name = readLine();
        if (!name.isEmpty()) {
            vehicle.setName(name);
        }

        System.out.print("Brand [" + vehicle.getBrand() + "]: ");
        String brand = readLine();
        if (!brand.isEmpty()) {
            vehicle.setBrand(brand);
        }

        System.out.print("Model [" + vehicle.getModel() + "]: ");
        String model = readLine();
        if (!model.isEmpty()) {
            vehicle.setModel(model);
        }

        System.out.print("Registration Number [" + vehicle.getRegistrationNumber() + "]: ");
        String reg = readLine();
        if (!reg.isEmpty()) {
            vehicle.setRegistrationNumber(reg.toUpperCase());
        }

        System.out.print("Price Per Day [" + Vehicle.formatInr(vehicle.getPricePerDay()) + "]: ");
        String priceInput = readLine();
        if (!priceInput.isEmpty()) {
            try {
                double newPrice = Double.parseDouble(priceInput);
                if (newPrice <= 0) {
                    System.out.println("[Validation Error] Price per day must be greater than 0.\n");
                    return;
                }
                vehicle.setPricePerDay(newPrice);
            } catch (NumberFormatException e) {
                System.out.println("[Validation Error] Invalid price entered.\n");
                return;
            }
        }

        System.out.print("Rating [" + String.format("%.1f", vehicle.getRating()) + "]: ");
        String ratingInput = readLine();
        if (!ratingInput.isEmpty()) {
            try {
                double newRating = Double.parseDouble(ratingInput);
                if (newRating < 0.0 || newRating > 5.0) {
                    System.out.println("[Validation Error] Rating must be between 0.0 and 5.0.\n");
                    return;
                }
                vehicle.setRating(newRating);
            } catch (NumberFormatException e) {
                System.out.println("[Validation Error] Invalid rating entered.\n");
                return;
            }
        }

        if (vehicle instanceof Car) {
            Car car = (Car) vehicle;
            System.out.print("Fuel Type [" + car.getFuelType() + "]: ");
            String fuel = readLine();
            if (!fuel.isEmpty()) {
                car.setFuelType(fuel);
            }

            System.out.print("Seating Capacity [" + car.getSeatingCapacity() + "]: ");
            String seatsInput = readLine();
            if (!seatsInput.isEmpty()) {
                try {
                    int seats = Integer.parseInt(seatsInput);
                    if (seats <= 0 || seats > 50) {
                        System.out.println("[Validation Error] Seating capacity must be between 1 and 50.\n");
                        return;
                    }
                    car.setSeatingCapacity(seats);
                } catch (NumberFormatException e) {
                    System.out.println("[Validation Error] Invalid seating capacity entered.\n");
                    return;
                }
            }
        } else if (vehicle instanceof Bike) {
            Bike bike = (Bike) vehicle;
            System.out.print("Engine Capacity cc [" + bike.getEngineCapacityCc() + "]: ");
            String ccInput = readLine();
            if (!ccInput.isEmpty()) {
                try {
                    int cc = Integer.parseInt(ccInput);
                    if (cc <= 0) {
                        System.out.println("[Validation Error] Engine capacity must be greater than 0.\n");
                        return;
                    }
                    bike.setEngineCapacityCc(cc);
                } catch (NumberFormatException e) {
                    System.out.println("[Validation Error] Invalid engine capacity entered.\n");
                    return;
                }
            }

            System.out.print("Helmet Included (" + (bike.isHelmetIncluded() ? "Y/n" : "y/N") + ", Enter to keep): ");
            String helmetInput = readLine();
            if (!helmetInput.isEmpty()) {
                bike.setHelmetIncluded("y".equalsIgnoreCase(helmetInput) || "yes".equalsIgnoreCase(helmetInput));
            }
        }

        if (!readYesNo("Save these changes to MySQL? (y/N): ", false)) {
            System.out.println("[Cancelled] Vehicle update discarded.\n");
            return;
        }

        try {
            vehicleService.updateVehicle(currentUser, vehicle);
            System.out.println("\n[Success] Vehicle updated in MySQL and fleet refreshed!\n");
        } catch (Exception e) {
            System.out.println("\n[Update Error] " + e.getMessage() + "\n");
        }
    }

    private void handleDeleteVehicle() {
        if (!ensureAdminSession()) {
            return;
        }

        System.out.println("\n----------------------------------------------------");
        System.out.println("                   DELETE VEHICLE                   ");
        System.out.println("----------------------------------------------------");

        String vehicleId = readNonEmptyLine("Enter Vehicle ID to delete: ");
        Vehicle vehicle;
        try {
            vehicle = vehicleService.getVehicleById(vehicleId);
        } catch (SQLException e) {
            System.out.println("[Database Error] Unable to lookup vehicle: " + e.getMessage());
            return;
        }

        if (vehicle == null) {
            System.out.println("[Not Found] No vehicle found with ID '" + vehicleId + "'.\n");
            return;
        }

        vehicle.displayVehicleDetails();

        try {
            if (vehicleService.hasActiveBookings(vehicle.getVehicleId())) {
                System.out.println("[Delete Blocked] Vehicle '" + vehicle.getVehicleId()
                        + "' has active booking(s) and cannot be deleted.\n");
                return;
            }
        } catch (SQLException e) {
            System.out.println("[Database Error] Unable to verify bookings: " + e.getMessage());
            return;
        }

        if (!readYesNo("Are you sure you want to permanently delete vehicle "
                + vehicle.getVehicleId() + "? (y/N): ", false)) {
            System.out.println("[Cancelled] Deletion aborted.\n");
            return;
        }

        try {
            vehicleService.deleteVehicle(currentUser, vehicle.getVehicleId());
            System.out.println("\n[Success] Vehicle '" + vehicle.getVehicleId()
                    + "' deleted from MySQL.\n");
        } catch (Exception e) {
            System.out.println("\n[Delete Error] " + e.getMessage() + "\n");
        }
    }

    private void handleVehicleAvailabilityMenu() {
        if (!ensureAdminSession()) {
            return;
        }

        boolean back = false;
        while (!back) {
            System.out.println("\n----------------------------------------------------");
            System.out.println("         ADMIN: VEHICLE AVAILABILITY MANAGEMENT     ");
            System.out.println("----------------------------------------------------");
            System.out.println(" 1. View Available Vehicles");
            System.out.println(" 2. View Rented / Unavailable Vehicles");
            System.out.println(" 3. Change Vehicle Availability");
            System.out.println(" 4. Return to Manage Vehicles");
            System.out.println("----------------------------------------------------");

            int choice = readInt("Enter choice (1-4): ", 1, 4);
            switch (choice) {
                case 1:
                    try {
                        List<Vehicle> available = vehicleService.getVehiclesByAvailabilityFromDatabase(true);
                        printAdminVehicleTable("Available Vehicles", available);
                    } catch (SQLException e) {
                        System.out.println("[Database Error] " + e.getMessage());
                    }
                    break;
                case 2:
                    try {
                        List<Vehicle> unavailable = vehicleService.getVehiclesByAvailabilityFromDatabase(false);
                        printAdminVehicleTable("Rented / Unavailable Vehicles", unavailable);
                    } catch (SQLException e) {
                        System.out.println("[Database Error] " + e.getMessage());
                    }
                    break;
                case 3:
                    handleChangeVehicleAvailability();
                    break;
                case 4:
                    back = true;
                    break;
                default:
                    System.out.println("[Error] Invalid option.");
                    break;
            }
        }
    }

    private void handleChangeVehicleAvailability() {
        String vehicleId = readNonEmptyLine("Enter Vehicle ID: ");
        Vehicle vehicle;
        boolean hasActive;
        try {
            vehicle = vehicleService.getVehicleById(vehicleId);
            if (vehicle == null) {
                System.out.println("[Not Found] No vehicle found with ID '" + vehicleId + "'.\n");
                return;
            }
            hasActive = vehicleService.hasActiveBookings(vehicle.getVehicleId());
        } catch (SQLException e) {
            System.out.println("[Database Error] " + e.getMessage());
            return;
        }

        System.out.println("\nVehicle        : " + vehicle.getName() + " [" + vehicle.getVehicleId() + "]");
        System.out.println("Current Status : " + vehicle.getAvailabilityStatus());
        System.out.println("Active Bookings: " + (hasActive ? "Yes" : "No"));

        System.out.println("\nSelect New Status:");
        System.out.println(" 1. AVAILABLE");
        System.out.println(" 2. RENTED");
        System.out.println(" 3. MAINTENANCE");
        System.out.println(" 4. Cancel");

        int opt = readInt("Enter choice (1-4): ", 1, 4);
        if (opt == 4) {
            return;
        }

        String targetStatus;
        String reason = "";
        if (opt == 1) {
            targetStatus = "AVAILABLE";
        } else if (opt == 2) {
            targetStatus = "RENTED";
        } else {
            targetStatus = "MAINTENANCE";
            reason = readNonEmptyLine("Enter valid reason for maintenance/unavailability (min 3 chars): ");
        }

        try {
            vehicleService.updateVehicleAvailability(currentUser, vehicle.getVehicleId(), targetStatus, reason);
            System.out.println("\n[Success] Vehicle '" + vehicle.getVehicleId()
                    + "' availability updated to " + targetStatus + ".\n");
        } catch (Exception e) {
            System.out.println("\n[Availability Update Error] " + e.getMessage() + "\n");
        }
    }

    private void printAdminVehicleTable(String title, List<Vehicle> list) {
        System.out.println("\n==================================== " + title + " (" + list.size() + ") ====================================");
        if (list.isEmpty()) {
            System.out.println("No vehicles found.");
            System.out.println("=====================================================================================================\n");
            return;
        }

        System.out.printf("%-7s | %-22s | %-5s | %-13s | %-15s | %-16s | %-12s\n",
                "ID", "Name", "Type", "Brand", "Model", "Price/Day", "Availability");
        System.out.println("-----------------------------------------------------------------------------------------------------------");

        for (Vehicle v : list) {
            System.out.printf("%-7s | %-22s | %-5s | %-13s | %-15s | %-16s | %-12s\n",
                    v.getVehicleId(),
                    truncate(v.getName(), 22),
                    v.getCategory(),
                    truncate(v.getBrand(), 13),
                    truncate(v.getModel(), 15),
                    Vehicle.formatInr(v.getPricePerDay()),
                    v.getAvailabilityStatus());
        }
        System.out.println("===========================================================================================================\n");
    }

    private void handleAdminCustomersMenu() {
        if (!ensureAdminSession()) {
            return;
        }

        boolean back = false;
        while (!back) {
            System.out.println("\n----------------------------------------------------");
            System.out.println("             ADMIN: CUSTOMER MANAGEMENT             ");
            System.out.println("----------------------------------------------------");
            System.out.println(" 1. View All Registered Customers");
            System.out.println(" 2. Search Customer (by ID, Name, or Email)");
            System.out.println(" 3. Return to Admin Dashboard");
            System.out.println("----------------------------------------------------");

            int choice = readInt("Enter choice (1-3): ", 1, 3);
            switch (choice) {
                case 1:
                    try {
                        List<Customer> customers = userService.getAllCustomers(currentUser);
                        printCustomersTable("Registered Customers", customers);
                    } catch (Exception e) {
                        System.out.println("[Error] Unable to fetch customers: " + e.getMessage());
                    }
                    break;
                case 2:
                    String query = readNonEmptyLine("Enter Customer ID, Name, or Email to search: ");
                    try {
                        List<Customer> matches = userService.searchCustomer(currentUser, query);
                        printCustomersTable("Customer Search Results for '" + query + "'", matches);
                    } catch (Exception e) {
                        System.out.println("[Error] Unable to search customers: " + e.getMessage());
                    }
                    break;
                case 3:
                    back = true;
                    break;
                default:
                    System.out.println("[Error] Invalid option.");
                    break;
            }
        }
    }

    private void printCustomersTable(String title, List<Customer> customers) {
        System.out.println("\n================================== " + title + " (" + customers.size() + ") ==================================");
        if (customers.isEmpty()) {
            System.out.println("No matching customers found.");
            System.out.println("==================================================================================================\n");
            return;
        }

        System.out.printf("%-13s | %-20s | %-26s | %-15s | %-15s\n",
                "Customer ID", "Name", "Email", "Phone", "Driving License");
        System.out.println("--------------------------------------------------------------------------------------------------");

        for (Customer c : customers) {
            System.out.printf("%-13s | %-20s | %-26s | %-15s | %-15s\n",
                    truncate(c.getUserId(), 13),
                    truncate(c.getName(), 20),
                    truncate(c.getEmail(), 26),
                    truncate(c.getFormattedPhoneNumber(), 15),
                    truncate(c.getDrivingLicenseNumber(), 15));
        }
        System.out.println("==================================================================================================\n");
    }

    private void handleAdminViewAllBookings() {
        if (!ensureAdminSession()) {
            return;
        }

        try {
            List<Booking> bookings = bookingService.getAllBookings(currentUser);
            printAdminBookingsTable("All System Bookings", bookings);
        } catch (Exception e) {
            System.out.println("[Error] Unable to load bookings: " + e.getMessage());
        }
    }

    private void handleAdminManageBookingsMenu() {
        if (!ensureAdminSession()) {
            return;
        }

        boolean back = false;
        while (!back) {
            System.out.println("\n----------------------------------------------------");
            System.out.println("              ADMIN: MANAGE BOOKINGS                ");
            System.out.println("----------------------------------------------------");
            System.out.println(" 1. Search Booking by Booking ID");
            System.out.println(" 2. View Bookings by Customer");
            System.out.println(" 3. View Bookings by Vehicle");
            System.out.println(" 4. Cancel a Booking");
            System.out.println(" 5. Return to Admin Dashboard");
            System.out.println("----------------------------------------------------");

            int choice = readInt("Enter choice (1-5): ", 1, 5);
            switch (choice) {
                case 1:
                    String bookingId = readNonEmptyLine("Enter Booking ID (e.g. BK-1001): ");
                    try {
                        Booking booking = bookingService.getBookingById(bookingId);
                        if (booking == null) {
                            System.out.println("[Not Found] No booking found with ID '" + bookingId + "'.\n");
                        } else {
                            booking.displayBookingDetails();
                        }
                    } catch (SQLException e) {
                        System.out.println("[Database Error] Unable to fetch booking: " + e.getMessage());
                    }
                    break;
                case 2:
                    String customerQuery = readNonEmptyLine("Enter Customer ID, Name, or Email: ");
                    try {
                        List<Booking> byCustomer = bookingService.getBookingsByCustomer(currentUser, customerQuery);
                        printAdminBookingsTable("Bookings for Customer '" + customerQuery + "'", byCustomer);
                    } catch (Exception e) {
                        System.out.println("[Error] Unable to fetch bookings: " + e.getMessage());
                    }
                    break;
                case 3:
                    String vehicleId = readNonEmptyLine("Enter Vehicle ID (e.g. V101): ");
                    try {
                        List<Booking> byVehicle = bookingService.getBookingsByVehicle(currentUser, vehicleId);
                        printAdminBookingsTable("Bookings for Vehicle '" + vehicleId + "'", byVehicle);
                    } catch (Exception e) {
                        System.out.println("[Error] Unable to fetch bookings: " + e.getMessage());
                    }
                    break;
                case 4:
                    handleAdminCancelBooking();
                    break;
                case 5:
                    back = true;
                    break;
                default:
                    System.out.println("[Error] Invalid option.");
                    break;
            }
        }
    }

    private void handleAdminCancelBooking() {
        String bookingId = readNonEmptyLine("Enter Booking ID to cancel: ");
        Booking booking;
        try {
            booking = bookingService.getBookingById(bookingId);
        } catch (SQLException e) {
            System.out.println("[Database Error] Unable to lookup booking: " + e.getMessage());
            return;
        }

        if (booking == null) {
            System.out.println("[Not Found] No booking found with ID '" + bookingId + "'.\n");
            return;
        }

        booking.displayBookingDetails();

        String status = booking.getBookingStatus();
        if (!"CONFIRMED".equalsIgnoreCase(status) && !"PENDING".equalsIgnoreCase(status)) {
            System.out.println("[Cancellation Blocked] Booking with status '" + status
                    + "' is not eligible for cancellation.\n");
            return;
        }

        if (!readYesNo("Confirm cancellation of booking " + booking.getBookingId() + "? (y/N): ", false)) {
            System.out.println("[Cancelled] Booking cancellation aborted.\n");
            return;
        }

        try {
            if (bookingService.cancelBooking(currentUser, booking.getBookingId())) {
                vehicleService.loadVehiclesFromDatabase();
                System.out.println("[Success] Booking cancelled and vehicle availability updated.\n");
            }
        } catch (Exception e) {
            System.out.println("[Cancellation Error] " + e.getMessage() + "\n");
        }
    }

    private void printAdminBookingsTable(String title, List<Booking> bookings) {
        System.out.println("\n============================================ " + title + " (" + bookings.size() + ") ============================================");
        if (bookings.isEmpty()) {
            System.out.println("No booking records found.");
            System.out.println("========================================================================================================================\n");
            return;
        }

        System.out.printf("%-11s | %-20s | %-22s | %-10s | %-24s | %-4s | %-16s | %-10s\n",
                "Booking ID", "Customer", "Vehicle", "Booked On", "Rental Dates", "Days", "Amount", "Status");
        System.out.println("--------------------------------------------------------------------------------------------------------------------------------------");

        for (Booking b : bookings) {
            String custText = b.getCustomer() != null
                    ? b.getCustomer().getUserId() + " " + b.getCustomer().getName()
                    : "N/A";
            String vehText = b.getVehicle() != null
                    ? b.getVehicle().getVehicleId() + " " + b.getVehicle().getName()
                    : "N/A";
            String bookedOn = b.getBookingDate() != null
                    ? b.getBookingDate().toLocalDateTime().toLocalDate().toString()
                    : "N/A";
            String rentalDates = (b.getStartDate() != null && b.getEndDate() != null)
                    ? b.getStartDate() + " -> " + b.getEndDate()
                    : "-";

            System.out.printf("%-11s | %-20s | %-22s | %-10s | %-24s | %-4d | %-16s | %-10s\n",
                    truncate(b.getBookingId(), 11),
                    truncate(custText, 20),
                    truncate(vehText, 22),
                    bookedOn,
                    truncate(rentalDates, 24),
                    b.getRentalDays(),
                    Vehicle.formatInr(b.getTotalAmountDecimal()),
                    b.getBookingStatus());
        }
        System.out.println("======================================================================================================================================\n");
    }

    private String truncate(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength - 2) + "..";
    }

    private String readNonEmptyLine(String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = readLine();
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("[Validation Error] This field cannot be empty.");
        }
    }

    private boolean readYesNo(String prompt, boolean defaultYes) {
        System.out.print(prompt);
        String ans = readLine();
        if (ans.isEmpty()) {
            return defaultYes;
        }
        return "y".equalsIgnoreCase(ans) || "yes".equalsIgnoreCase(ans);
    }

    private LocalDate readLocalDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = readLine();
            try {
                return LocalDate.parse(line, DateTimeFormatter.ISO_LOCAL_DATE);
            } catch (DateTimeParseException e) {
                System.out.println("[Validation Error] Invalid date. Please enter a valid date in yyyy-MM-dd format (e.g. 2026-12-15).");
            }
        }
    }

    private double readDouble(String prompt, double min, double max) {
        while (true) {
            if (!prompt.isEmpty()) {
                System.out.print(prompt);
            }
            String line = readLine();
            try {
                double val = Double.parseDouble(line);
                if (val >= min && val <= max) {
                    return val;
                }
                System.out.printf("[Validation Error] Please enter a number between %.2f and %.2f.\n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("[Validation Error] Invalid input. Please enter a valid decimal number.");
            }
        }
    }

    private String readLine() {
        if (!scanner.hasNextLine()) {
            throw new IllegalStateException("End of input stream.");
        }
        String input = scanner.nextLine();

        if (input != null) {
            return input.trim();
        }

        return "";
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            if (!prompt.isEmpty()) {
                System.out.print(prompt);
            }

            String line = readLine();

            try {
                int val = Integer.parseInt(line);

                if (val >= min && val <= max) {
                    return val;
                }

                System.out.printf(
                        "[Validation Error] Please enter a number between %d and %d.\n",
                        min, max);

            } catch (NumberFormatException e) {
                System.out.println("[Validation Error] Invalid input. Please enter a valid integer.");
            }
        }
    }
}