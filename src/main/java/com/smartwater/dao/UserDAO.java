package com.smartwater.dao;

import com.smartwater.model.User;
import com.smartwater.store.InMemoryDataStore;
import com.smartwater.util.PasswordUtils;

public class UserDAO {

    public boolean register(User user) {
        synchronized (InMemoryDataStore.USERS) {
            boolean exists = InMemoryDataStore.USERS.stream()
                .anyMatch(existing -> existing.getEmail().equalsIgnoreCase(user.getEmail()));
            if (exists) {
                return false;
            }
            user.setPassword(PasswordUtils.hash(user.getPassword()));
            user.setId(InMemoryDataStore.nextUserId());
            InMemoryDataStore.USERS.add(user);
            return true;
        }
    }

    public User login(String email, String password) {
        synchronized (InMemoryDataStore.USERS) {
            return InMemoryDataStore.USERS.stream()
                .filter(user -> user.getEmail().equalsIgnoreCase(email)
                    && PasswordUtils.verify(password, user.getPassword()))
                .findFirst()
                .orElse(null);
        }
    }
}
