package com.rentiq.service;

import com.rentiq.model.Booking;
import com.rentiq.model.Car;
import com.rentiq.model.Customer;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingServiceTest {

    @Test
    void calculateRentalDaysUsesExclusiveEndDate() {
        LocalDate start = LocalDate.of(2026, 12, 15);
        LocalDate end = LocalDate.of(2026, 12, 18);
        assertEquals(3, BookingService.calculateRentalDays(start, end));
        assertEquals(1, BookingService.calculateRentalDays(start, start.plusDays(1)));
    }

    @Test
    void calculateRentalDaysRejectsInvalidRanges() {
        LocalDate date = LocalDate.of(2026, 12, 15);
        assertThrows(IllegalArgumentException.class,
                () -> BookingService.calculateRentalDays(date, date));
        assertThrows(IllegalArgumentException.class,
                () -> BookingService.calculateRentalDays(date, date.minusDays(1)));
    }

    @Test
    void calculateTotalAmountUsesBigDecimalPrecision() {
        BigDecimal total = BookingService.calculateTotalAmount(new BigDecimal("2000.00"), 3);
        assertEquals(new BigDecimal("6000.00"), total);

        BigDecimal fractional = BookingService.calculateTotalAmount(new BigDecimal("85.55"), 3);
        assertEquals(new BigDecimal("256.65"), fractional);
    }

    @Test
    void calculateTotalAmountRejectsInvalidInputs() {
        assertThrows(IllegalArgumentException.class,
                () -> BookingService.calculateTotalAmount(new BigDecimal("-10.00"), 2));
        assertThrows(IllegalArgumentException.class,
                () -> BookingService.calculateTotalAmount(new BigDecimal("50.00"), 0));
    }

    @Test
    void datesOverlapDetectsOverlappingAndExclusiveCheckoutBoundaries() {
        LocalDate existingStart = LocalDate.of(2026, 12, 15);
        LocalDate existingEnd = LocalDate.of(2026, 12, 18);

        // Overlapping cases
        assertTrue(BookingService.datesOverlap(
                LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 19),
                existingStart, existingEnd));
        assertTrue(BookingService.datesOverlap(
                LocalDate.of(2026, 12, 13), LocalDate.of(2026, 12, 16),
                existingStart, existingEnd));
        assertTrue(BookingService.datesOverlap(
                LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 20),
                existingStart, existingEnd));
        assertTrue(BookingService.datesOverlap(
                existingStart, existingEnd, existingStart, existingEnd));

        // Non-overlapping adjacent cases (exclusive end date)
        assertFalse(BookingService.datesOverlap(
                LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 20),
                existingStart, existingEnd));
        assertFalse(BookingService.datesOverlap(
                LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 15),
                existingStart, existingEnd));
    }

    @Test
    void validateBookingDatesRejectsPastStartAndInvalidEnd() {
        LocalDate today = LocalDate.now();
        assertThrows(IllegalArgumentException.class,
                () -> BookingService.validateBookingDates(today.minusDays(1), today.plusDays(2)));
        assertThrows(IllegalArgumentException.class,
                () -> BookingService.validateBookingDates(today.plusDays(2), today.plusDays(2)));
        assertThrows(IllegalArgumentException.class,
                () -> BookingService.validateBookingDates(today.plusDays(3), today.plusDays(1)));

        BookingService.validateBookingDates(today, today.plusDays(1));
    }

    @Test
    void bookingModelComputesDurationAndTotalAmountFromDates() {
        Customer customer = new Customer("U1001", "Alice", "alice@example.com", "1234567", "DL-1");
        Car car = new Car("V101", "Tesla", "Model 3", "TS-01-EV", 85.00, true, 5, "Electric");
        Booking booking = new Booking("BK-TEST", customer, car,
                LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 18));

        assertEquals(3, booking.getRentalDays());
        assertEquals(new BigDecimal("255.00"), booking.getTotalAmountDecimal());
        assertEquals(255.00, booking.getTotalAmount(), 0.001);
    }
}
