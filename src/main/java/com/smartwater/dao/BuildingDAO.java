package com.smartwater.dao;

import java.util.List;

import com.smartwater.model.Building;
import com.smartwater.store.InMemoryDataStore;

public class BuildingDAO {
    public List<Building> findAll() {
        synchronized (InMemoryDataStore.BUILDINGS) {
            return List.copyOf(InMemoryDataStore.BUILDINGS);
        }
    }

    public Building findById(int buildingId) {
        synchronized (InMemoryDataStore.BUILDINGS) {
            return InMemoryDataStore.BUILDINGS.stream()
                .filter(building -> building.getId() == buildingId)
                .findFirst()
                .orElse(null);
        }
    }

    public boolean addBuilding(Building building) {
        synchronized (InMemoryDataStore.BUILDINGS) {
            boolean exists = InMemoryDataStore.BUILDINGS.stream()
                .anyMatch(existing -> existing.getName().equalsIgnoreCase(building.getName())
                    && existing.getLocation().equalsIgnoreCase(building.getLocation()));
            if (exists) {
                return false;
            }
            building.setId(InMemoryDataStore.nextBuildingId());
            InMemoryDataStore.BUILDINGS.add(building);
            return true;
        }
    }
}
