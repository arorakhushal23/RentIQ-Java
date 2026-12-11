package com.rentiq.model;

import java.sql.Timestamp;

/**
 * Represents a customer's favourite vehicle record persisted in the favourite_vehicles table.
 */
public class FavouriteVehicle {
    private long favouriteId;
    private String userId;
    private String vehicleId;
    private Timestamp createdAt;

    public FavouriteVehicle() {
    }

    public FavouriteVehicle(String userId, String vehicleId) {
        this.userId = userId;
        this.vehicleId = vehicleId;
    }

    public FavouriteVehicle(long favouriteId, String userId, String vehicleId, Timestamp createdAt) {
        this.favouriteId = favouriteId;
        this.userId = userId;
        this.vehicleId = vehicleId;
        this.createdAt = createdAt;
    }

    public long getFavouriteId() {
        return this.favouriteId;
    }

    public void setFavouriteId(long favouriteId) {
        this.favouriteId = favouriteId;
    }

    public String getUserId() {
        return this.userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getVehicleId() {
        return this.vehicleId;
    }

    public void setVehicleId(String vehicleId) {
        this.vehicleId = vehicleId;
    }

    public Timestamp getCreatedAt() {
        return this.createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public void displayFavouriteInfo() {
        System.out.println("Favourite ID : " + this.favouriteId);
        System.out.println("Customer ID  : " + this.userId);
        System.out.println("Vehicle ID   : " + this.vehicleId);
        System.out.println("Added On     : " + this.createdAt);
    }
}
