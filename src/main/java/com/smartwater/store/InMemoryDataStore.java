package com.smartwater.store;

import java.time.LocalDate;
import java.util.Collections;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.smartwater.model.Building;
import com.smartwater.model.User;
import com.smartwater.model.WaterUsage;
import com.smartwater.util.PasswordUtils;

public final class InMemoryDataStore {

    // FIX #6: Use synchronized lists to prevent ConcurrentModificationException
    // under concurrent servlet requests.
    public static final List<Building> BUILDINGS = Collections.synchronizedList(new ArrayList<>());
    public static final List<User>     USERS     = Collections.synchronizedList(new ArrayList<>());
    public static final List<WaterUsage> USAGES  = Collections.synchronizedList(new ArrayList<>());

    // FIX #2: Start generators AFTER the seed data IDs so there are no collisions.
    // Seed has 2 buildings (IDs 1, 2) and 2 users (IDs 1, 2), so generators start at 2
    // and incrementAndGet() will return 3 for the first new record — safe.
    private static final AtomicInteger BUILDING_ID_GEN = new AtomicInteger(2);
    private static final AtomicInteger USER_ID_GEN     = new AtomicInteger(2);
    private static final AtomicInteger USAGE_ID_GEN    = new AtomicInteger(0);

    static {
        BUILDINGS.add(new Building(1, "Hostel Block A",    "Hostel",   "North Campus",   25000));
        BUILDINGS.add(new Building(2, "Classroom Block C", "Academic", "Central Campus", 18000));

        // FIX #3: Seed passwords are now hashed — plain text is never stored.
        USERS.add(new User(1, "Admin One", "admin@smartwater.local", PasswordUtils.hash("admin123"), "ADMIN", 1));
        USERS.add(new User(2, "User One",  "user@smartwater.local",  PasswordUtils.hash("user123"),  "USER",  1));

        USAGES.add(new WaterUsage(nextUsageId(), 1, 2, LocalDate.now().minusDays(3), 840));
        USAGES.add(new WaterUsage(nextUsageId(), 1, 2, LocalDate.now().minusDays(2), 910));
        USAGES.add(new WaterUsage(nextUsageId(), 1, 2, LocalDate.now().minusDays(1), 1000));
    }

    private InMemoryDataStore() {
    }

    public static int nextUserId() {
        return USER_ID_GEN.incrementAndGet();
    }

    public static int nextUsageId() {
        return USAGE_ID_GEN.incrementAndGet();
    }

    public static int nextBuildingId() {
        return BUILDING_ID_GEN.incrementAndGet();
    }
}