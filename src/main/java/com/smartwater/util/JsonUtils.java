package com.smartwater.util;

import java.util.List;

import com.smartwater.model.Building;
import com.smartwater.model.MonthlyUsageSummary;
import com.smartwater.model.User;
import com.smartwater.model.WaterUsage;

/**
 * Lightweight JSON serializer for all models.
 * No external library needed — works with plain Java.
 */
public final class JsonUtils {

    private JsonUtils() {
    }

    // ─── Primitives ──────────────────────────────────────────────────────────

    public static String success(String message) {
        return "{\"success\":true,\"message\":" + quote(message) + "}";
    }

    public static String error(String message) {
        return "{\"success\":false,\"error\":" + quote(message) + "}";
    }

    // ─── Building ─────────────────────────────────────────────────────────────

    public static String toJson(Building b) {
        return "{"
            + "\"id\":" + b.getId() + ","
            + "\"name\":" + quote(b.getName()) + ","
            + "\"type\":" + quote(b.getType()) + ","
            + "\"location\":" + quote(b.getLocation()) + ","
            + "\"thresholdLiters\":" + b.getThresholdLiters()
            + "}";
    }

    public static String buildingsToJson(List<Building> buildings) {
        return toJsonArray(buildings, JsonUtils::toJson);
    }

    // ─── User ─────────────────────────────────────────────────────────────────

    /** Serializes user — intentionally omits password field for security. */
    public static String toJson(User u) {
        return "{"
            + "\"id\":" + u.getId() + ","
            + "\"name\":" + quote(u.getName()) + ","
            + "\"email\":" + quote(u.getEmail()) + ","
            + "\"role\":" + quote(u.getRole()) + ","
            + "\"buildingId\":" + u.getBuildingId()
            + "}";
    }

    // ─── WaterUsage ───────────────────────────────────────────────────────────

    public static String toJson(WaterUsage w) {
        return "{"
            + "\"id\":" + w.getId() + ","
            + "\"buildingId\":" + w.getBuildingId() + ","
            + "\"userId\":" + w.getUserId() + ","
            + "\"usageDate\":" + quote(w.getUsageDate().toString()) + ","
            + "\"litersUsed\":" + w.getLitersUsed()
            + "}";
    }

    public static String usagesToJson(List<WaterUsage> usages) {
        return toJsonArray(usages, JsonUtils::toJson);
    }

    // ─── MonthlyUsageSummary ──────────────────────────────────────────────────

    public static String toJson(MonthlyUsageSummary s) {
        return "{"
            + "\"monthLabel\":" + quote(s.getMonthLabel()) + ","
            + "\"totalLiters\":" + s.getTotalLiters()
            + "}";
    }

    public static String summariesToJson(List<MonthlyUsageSummary> summaries) {
        return toJsonArray(summaries, JsonUtils::toJson);
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private static <T> String toJsonArray(List<T> items, java.util.function.Function<T, String> serializer) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            sb.append(serializer.apply(items.get(i)));
            if (i < items.size() - 1) {
                sb.append(",");
            }
        }
        sb.append("]");
        return sb.toString();
    }

    /** Escapes a string value and wraps it in double quotes. */
    private static String quote(String value) {
        if (value == null) {
            return "null";
        }
        return "\"" + value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
            + "\"";
    }
}