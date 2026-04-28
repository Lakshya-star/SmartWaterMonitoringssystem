package com.smartwater.model;

public class MonthlyUsageSummary {
    private String monthLabel;
    private double totalLiters;

    public MonthlyUsageSummary(String monthLabel, double totalLiters) {
        this.monthLabel = monthLabel;
        this.totalLiters = totalLiters;
    }

    public String getMonthLabel() {
        return monthLabel;
    }

    public double getTotalLiters() {
        return totalLiters;
    }
}
