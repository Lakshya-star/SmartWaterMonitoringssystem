package com.smartwater.model;

import java.time.LocalDate;

public class WaterUsage {
    private int id;
    private int buildingId;
    private int userId;
    private LocalDate usageDate;
    private double litersUsed;

    public WaterUsage() {
    }

    public WaterUsage(int id, int buildingId, int userId, LocalDate usageDate, double litersUsed) {
        this.id = id;
        this.buildingId = buildingId;
        this.userId = userId;
        this.usageDate = usageDate;
        this.litersUsed = litersUsed;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getBuildingId() {
        return buildingId;
    }

    public void setBuildingId(int buildingId) {
        this.buildingId = buildingId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public LocalDate getUsageDate() {
        return usageDate;
    }

    public void setUsageDate(LocalDate usageDate) {
        this.usageDate = usageDate;
    }

    public double getLitersUsed() {
        return litersUsed;
    }

    public void setLitersUsed(double litersUsed) {
        this.litersUsed = litersUsed;
    }
}
