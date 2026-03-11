package com.identity.identityservice.repository;

import com.identity.identityservice.model.User;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory user repository backed by a ConcurrentHashMap.
 * Stores user records keyed by user ID.
 */
@Repository
public class UserRepository {

    private final Map<String, User> userStore = new ConcurrentHashMap<>();

    public User save(User user) {
        userStore.put(user.getId(), user);
        return user;
    }

    public Optional<User> findById(String id) {
        return Optional.ofNullable(userStore.get(id));
    }

    public Optional<User> findByUsername(String username) {
        return userStore.values().stream()
                .filter(u -> u.getUsername().equalsIgnoreCase(username))
                .findFirst();
    }

    public Optional<User> findByEmail(String email) {
        return userStore.values().stream()
                .filter(u -> u.getEmail().equalsIgnoreCase(email))
                .findFirst();
    }

    public Optional<User> findByPhone(String phone) {
        return userStore.values().stream()
                .filter(u -> phone.equals(u.getPhone()))
                .findFirst();
    }

    public Optional<User> findByUsernameOrEmail(String usernameOrEmail) {
        return userStore.values().stream()
                .filter(u -> u.getUsername().equalsIgnoreCase(usernameOrEmail)
                        || u.getEmail().equalsIgnoreCase(usernameOrEmail))
                .findFirst();
    }

    public Optional<User> findByPasswordResetToken(String token) {
        return userStore.values().stream()
                .filter(u -> token.equals(u.getPasswordResetToken()))
                .findFirst();
    }

    public boolean existsByUsername(String username) {
        return userStore.values().stream()
                .anyMatch(u -> u.getUsername().equalsIgnoreCase(username));
    }

    public boolean existsByEmail(String email) {
        return userStore.values().stream()
                .anyMatch(u -> u.getEmail().equalsIgnoreCase(email));
    }

    public boolean existsByPhone(String phone) {
        return userStore.values().stream()
                .anyMatch(u -> phone.equals(u.getPhone()));
    }

    public void deleteById(String id) {
        userStore.remove(id);
    }

    public int count() {
        return userStore.size();
    }
}
