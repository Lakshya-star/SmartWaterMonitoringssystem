package com.smartwater.dao;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.smartwater.model.MonthlyUsageSummary;
import com.smartwater.model.WaterUsage;
import com.smartwater.store.InMemoryDataStore;

public class WaterUsageDAO {
    public boolean addUsage(WaterUsage usage) {
        synchronized (InMemoryDataStore.USAGES) {
            usage.setId(InMemoryDataStore.nextUsageId());
            InMemoryDataStore.USAGES.add(usage);
            return true;
        }
    }

    public double getMonthTotal(int buildingId, YearMonth month) {
        synchronized (InMemoryDataStore.USAGES) {
            return InMemoryDataStore.USAGES.stream()
                .filter(usage -> usage.getBuildingId() == buildingId)
                .filter(usage -> YearMonth.from(usage.getUsageDate()).equals(month))
                .mapToDouble(WaterUsage::getLitersUsed)
                .sum();
        }
    }

    public List<MonthlyUsageSummary> getLastSixMonths(int buildingId) {
        List<MonthlyUsageSummary> summaries = new ArrayList<>();
        DateTimeFormatter labelFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
        YearMonth now = YearMonth.now();

        for (int i = 5; i >= 0; i--) {
            YearMonth month = now.minusMonths(i);
            double total = getMonthTotal(buildingId, month);
            summaries.add(new MonthlyUsageSummary(month.format(labelFormatter), total));
        }

        return summaries;
    }

    public List<WaterUsage> getTopUsageEntries(int buildingId, int limit) {
        synchronized (InMemoryDataStore.USAGES) {
            List<WaterUsage> usages = new ArrayList<>(InMemoryDataStore.USAGES.stream()
                .filter(usage -> usage.getBuildingId() == buildingId)
                .toList());
            usages.sort(Comparator.comparingDouble(WaterUsage::getLitersUsed).reversed());
            return usages.stream().limit(limit).toList();
        }
    }

    public List<WaterUsage> getByMonth(int buildingId, YearMonth month) {
        synchronized (InMemoryDataStore.USAGES) {
            return InMemoryDataStore.USAGES.stream()
                .filter(usage -> usage.getBuildingId() == buildingId)
                .filter(usage -> YearMonth.from(usage.getUsageDate()).equals(month))
                .sorted(Comparator.comparing(WaterUsage::getUsageDate))
                .toList();
        }
    }

    public double getDateRangeTotal(int buildingId, LocalDate from, LocalDate to) {
        synchronized (InMemoryDataStore.USAGES) {
            return InMemoryDataStore.USAGES.stream()
                .filter(usage -> usage.getBuildingId() == buildingId)
                .filter(usage -> !usage.getUsageDate().isBefore(from) && !usage.getUsageDate().isAfter(to))
                .mapToDouble(WaterUsage::getLitersUsed)
                .sum();
        }
    }

    public List<WaterUsage> getByDateRange(int buildingId, LocalDate from, LocalDate to) {
        synchronized (InMemoryDataStore.USAGES) {
            return InMemoryDataStore.USAGES.stream()
                .filter(usage -> usage.getBuildingId() == buildingId)
                .filter(usage -> !usage.getUsageDate().isBefore(from) && !usage.getUsageDate().isAfter(to))
                .sorted(Comparator.comparing(WaterUsage::getUsageDate).reversed())
                .toList();
        }
    }

    public static double calculateBill(double liters) {
        if (liters <= 10000) {
            return liters * 0.005;
        }
        if (liters <= 25000) {
            return (10000 * 0.005) + ((liters - 10000) * 0.007);
        }
        return (10000 * 0.005) + (15000 * 0.007) + ((liters - 25000) * 0.010);
    }

    public static String suggestTip(double monthTotal, double threshold) {
        if (monthTotal > threshold * 1.2) {
            return "Critical over-usage: inspect leak points and install low-flow fixtures.";
        }
        if (monthTotal > threshold) {
            return "Moderate over-usage: reduce cleaning and irrigation timings.";
        }
        return "Usage is healthy. Continue monitoring and preventive maintenance.";
    }

    public WaterUsage buildUsage(int buildingId, int userId, double litersUsed, LocalDate date) {
        return new WaterUsage(0, buildingId, userId, date, litersUsed);
    }
}
