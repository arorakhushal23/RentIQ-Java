package com.rentiq.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

public abstract class Vehicle implements Comparable<Vehicle> {
    private static final Locale INDIA_LOCALE = Locale.forLanguageTag("en-IN");

    private String vehicleId;
    private String name;
    private String brand;
    private String model;
    private String category;
    private String registrationNumber;
    private double pricePerDay;
    private boolean available;
    private String availabilityStatus;
    private double rating;

    public Vehicle() {
        this.available = true;
        this.availabilityStatus = "AVAILABLE";
        this.rating = 5.0;
    }

    public Vehicle(String vehicleId, String brand, String model, String category,
                   String registrationNumber, double pricePerDay, boolean available) {
        this(vehicleId, brand, model, category, registrationNumber, pricePerDay, available, 5.0);
    }

    public Vehicle(String vehicleId, String brand, String model, String category,
                   double pricePerDay, boolean available) {
        this(vehicleId, brand, model, category, "N/A", pricePerDay, available, 5.0);
    }

    public Vehicle(String vehicleId, String brand, String model, String category,
                   String registrationNumber, double pricePerDay, boolean available, double rating) {
        this.vehicleId = vehicleId;
        this.brand = brand;
        this.model = model;
        this.category = category;
        this.registrationNumber = registrationNumber;
        this.pricePerDay = pricePerDay;
        this.available = available;
        this.availabilityStatus = available ? "AVAILABLE" : "RENTED";
        this.rating = rating;
    }

    @Override
    public int compareTo(Vehicle other) {
        if (other == null || other.vehicleId == null) {
            return 1;
        }
        if (this.vehicleId == null) {
            return -1;
        }
        return this.vehicleId.compareToIgnoreCase(other.vehicleId);
    }

    public String getName() {
        if (this.name != null && !this.name.trim().isEmpty()) {
            return this.name;
        }
        if (this.brand != null && this.model != null) {
            return this.brand + " " + this.model;
        } else if (this.brand != null) {
            return this.brand;
        } else if (this.model != null) {
            return this.model;
        }
        return "";
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean bookVehicle() {
        if (this.available) {
            this.available = false;
            this.availabilityStatus = "RENTED";
            return true;
        }
        return false;
    }

    public boolean cancelBooking() {
        if (!this.available) {
            this.available = true;
            this.availabilityStatus = "AVAILABLE";
            return true;
        }
        return false;
    }

    public boolean isAvailable() {
        return this.available;
    }

    public abstract double calculateRentalCost(int days);

    public String getVehicleId() {
        return this.vehicleId;
    }

    public void setVehicleId(String vehicleId) {
        this.vehicleId = vehicleId;
    }

    public String getBrand() {
        return this.brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return this.model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getCategory() {
        return this.category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getRegistrationNumber() {
        return this.registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public double getPricePerDay() {
        return this.pricePerDay;
    }

    public void setPricePerDay(double pricePerDay) {
        this.pricePerDay = pricePerDay;
    }

    public boolean getAvailable() {
        return this.available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
        if (available) {
            this.availabilityStatus = "AVAILABLE";
        } else if (!"MAINTENANCE".equalsIgnoreCase(this.availabilityStatus)) {
            this.availabilityStatus = "RENTED";
        }
    }

    public String getAvailabilityStatus() {
        if (this.availabilityStatus != null && !this.availabilityStatus.isEmpty()) {
            return this.availabilityStatus;
        }
        return this.available ? "AVAILABLE" : "RENTED";
    }

    public void setAvailabilityStatus(String availabilityStatus) {
        if (availabilityStatus == null || availabilityStatus.trim().isEmpty()) {
            this.availabilityStatus = "AVAILABLE";
            this.available = true;
            return;
        }
        this.availabilityStatus = availabilityStatus.trim().toUpperCase();
        this.available = "AVAILABLE".equalsIgnoreCase(this.availabilityStatus);
    }

    public double getRating() {
        return this.rating;
    }

    public void setRating(double rating) {
        this.rating = rating;
    }

    public void updateAvailability(boolean available) {
        setAvailable(available);
    }

    public static String formatInr(BigDecimal amount) {
        BigDecimal safeAmount = (amount != null) ? amount : BigDecimal.ZERO;
        BigDecimal scaled = safeAmount.setScale(2, RoundingMode.HALF_UP);
        boolean negative = scaled.signum() < 0;
        String plain = scaled.abs().toPlainString();

        int dotIndex = plain.indexOf('.');
        String intPart = (dotIndex >= 0) ? plain.substring(0, dotIndex) : plain;
        String decPart = (dotIndex >= 0) ? plain.substring(dotIndex) : ".00";

        String groupedInt;
        if (intPart.length() <= 3) {
            groupedInt = intPart;
        } else {
            String lastThree = intPart.substring(intPart.length() - 3);
            String remaining = intPart.substring(0, intPart.length() - 3);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < remaining.length(); i++) {
                if (i > 0 && (remaining.length() - i) % 2 == 0) {
                    sb.append(',');
                }
                sb.append(remaining.charAt(i));
            }
            sb.append(',').append(lastThree);
            groupedInt = sb.toString();
        }

        String symbol = NumberFormat.getCurrencyInstance(INDIA_LOCALE)
                .getCurrency()
                .getSymbol(INDIA_LOCALE);
        return (negative ? "-" : "") + symbol + groupedInt + decPart;
    }

    public static String formatInr(double amount) {
        return formatInr(BigDecimal.valueOf(amount));
    }

    public void displayVehicleDetails() {
        String statusText;
        if (this.available) {
            statusText = "Available";
        } else {
            statusText = "Rented / Unavailable";
        }

        System.out.println("----- Vehicle Details -----");
        System.out.println("Vehicle ID          : " + this.vehicleId);
        System.out.println("Brand & Model       : " + getName());
        System.out.println("Category            : " + this.category);
        System.out.println("Registration Number : " + this.registrationNumber);
        System.out.println("Price Per Day       : " + formatInr(this.pricePerDay));
        System.out.println("Customer Rating     : " + String.format("%.1f", this.rating) + " / 5.0");
        System.out.println("Availability        : " + statusText);
        System.out.println("---------------------------");
    }
}
