package com.smartwater.model;

public class Building {
    private int id;
    private String name;
    private String type;
    private String location;
    private double thresholdLiters;

    public Building() {
    }

    public Building(int id, String name, String type, String location, double thresholdLiters) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.location = location;
        this.thresholdLiters = thresholdLiters;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public double getThresholdLiters() {
        return thresholdLiters;
    }

    public void setThresholdLiters(double thresholdLiters) {
        this.thresholdLiters = thresholdLiters;
    }
}
