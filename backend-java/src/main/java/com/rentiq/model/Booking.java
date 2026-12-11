package com.rentiq.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Booking {

    private static int idCounter = 1000;
    private static int totalBookingsCount = 0;

    private String bookingId;
    private Customer customer;
    private Vehicle vehicle;
    private LocalDate startDate;
    private LocalDate endDate;
    private Timestamp bookingDate;
    private int rentalDays;
    private BigDecimal totalAmountDecimal;
    private String bookingStatus;

    public Booking() {
        this.totalAmountDecimal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        totalBookingsCount++;
    }

    public Booking(Customer customer, Vehicle vehicle, int rentalDays) {
        this(generateNextBookingId(), customer, vehicle, rentalDays);
    }

    public Booking(String bookingId, Customer customer, Vehicle vehicle, int rentalDays) {
        this.bookingId = bookingId;
        this.customer = customer;
        this.vehicle = vehicle;
        this.rentalDays = rentalDays;
        this.totalAmountDecimal = calculateRentalCostDecimal();
        this.bookingStatus = "CONFIRMED";
        totalBookingsCount++;
    }

    public Booking(String bookingId, Customer customer, Vehicle vehicle,
                   LocalDate startDate, LocalDate endDate) {
        this.bookingId = bookingId;
        this.customer = customer;
        this.vehicle = vehicle;
        this.startDate = startDate;
        this.endDate = endDate;
        if (startDate != null && endDate != null && endDate.isAfter(startDate)) {
            this.rentalDays = (int) ChronoUnit.DAYS.between(startDate, endDate);
        } else {
            this.rentalDays = 0;
        }
        this.totalAmountDecimal = calculateRentalCostDecimal();
        this.bookingStatus = "CONFIRMED";
        totalBookingsCount++;
    }

    public static String generateNextBookingId() {
        idCounter++;
        return "BK-" + idCounter;
    }

    public static int getTotalBookingsCount() {
        return totalBookingsCount;
    }

    public BigDecimal calculateRentalCostDecimal() {
        if (this.vehicle != null && this.rentalDays > 0) {
            return BigDecimal.valueOf(this.vehicle.getPricePerDay())
                    .multiply(BigDecimal.valueOf(this.rentalDays))
                    .setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public double calculateRentalCost() {
        return calculateRentalCostDecimal().doubleValue();
    }

    public String getBookingId() {
        return this.bookingId;
    }

    public void setBookingId(String bookingId) {
        this.bookingId = bookingId;
    }

    public Customer getCustomer() {
        return this.customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
        this.totalAmountDecimal = calculateRentalCostDecimal();
    }

    public Vehicle getVehicle() {
        return this.vehicle;
    }

    public void setVehicle(Vehicle vehicle) {
        this.vehicle = vehicle;
        this.totalAmountDecimal = calculateRentalCostDecimal();
    }

    public LocalDate getStartDate() {
        return this.startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return this.endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public Timestamp getBookingDate() {
        return this.bookingDate;
    }

    public void setBookingDate(Timestamp bookingDate) {
        this.bookingDate = bookingDate;
    }

    public int getRentalDays() {
        return this.rentalDays;
    }

    public void setRentalDays(int rentalDays) {
        this.rentalDays = rentalDays;
        this.totalAmountDecimal = calculateRentalCostDecimal();
    }

    public BigDecimal getTotalAmountDecimal() {
        return this.totalAmountDecimal;
    }

    public void setTotalAmountDecimal(BigDecimal totalAmountDecimal) {
        this.totalAmountDecimal = (totalAmountDecimal != null)
                ? totalAmountDecimal.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    public double getTotalAmount() {
        return this.totalAmountDecimal.doubleValue();
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmountDecimal = BigDecimal.valueOf(totalAmount).setScale(2, RoundingMode.HALF_UP);
    }

    public String getBookingStatus() {
        return this.bookingStatus;
    }

    public void setBookingStatus(String bookingStatus) {
        this.bookingStatus = bookingStatus;
    }

    public void displayBookingDetails() {
        System.out.println("================ Booking Summary ================");
        System.out.println("Booking ID     : " + this.bookingId);
        System.out.println("Status         : " + this.bookingStatus);
        if (this.bookingDate != null) {
            System.out.println("Booking Date   : " + this.bookingDate.toLocalDateTime().toLocalDate());
        }
        if (this.customer != null) {
            System.out.println("Customer       : " + this.customer.getName() + " (ID: " + this.customer.getUserId() + ")");
            System.out.println("Driving License: " + this.customer.getDrivingLicenseNumber());
            System.out.println("Contact Phone  : " + this.customer.getFormattedPhoneNumber());
        }
        if (this.vehicle != null) {
            System.out.println("Vehicle Name   : " + this.vehicle.getName() + " (" + this.vehicle.getCategory() + ")");
            System.out.println("Vehicle ID     : " + this.vehicle.getVehicleId());
            System.out.println("Plate Number   : " + this.vehicle.getRegistrationNumber());
            System.out.println("Rate Per Day   : " + Vehicle.formatInr(this.vehicle.getPricePerDay()));
        }
        if (this.startDate != null && this.endDate != null) {
            System.out.println("Start Date     : " + this.startDate);
            System.out.println("End Date       : " + this.endDate + " (Exclusive Checkout)");
        }
        System.out.println("Rental Duration: " + this.rentalDays + " day(s)");
        System.out.println("Total Amount   : " + Vehicle.formatInr(getTotalAmountDecimal()));
        System.out.println("=================================================");
    }
}
