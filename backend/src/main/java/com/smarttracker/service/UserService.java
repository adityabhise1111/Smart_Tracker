package com.smarttracker.service;

import com.smarttracker.dto.CreateUserRequest;
import com.smarttracker.exception.ConflictException;
import com.smarttracker.exception.ResourceNotFoundException;
import com.smarttracker.model.User;
import com.smarttracker.repository.StorageRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class UserService {

    private static final List<String> PALETTE = List.of(
            "#10b981", "#3b82f6", "#8b5cf6", "#f59e0b", "#ec4899", "#06b6d4", "#ef4444"
    );

    private final StorageRepository storageRepository;

    public UserService(StorageRepository storageRepository) {
        this.storageRepository = storageRepository;
    }

    public List<User> listUsers() {
        return storageRepository.read(store -> store.getUsers().values().stream()
                .sorted(Comparator.comparing(User::getName, String.CASE_INSENSITIVE_ORDER))
                .toList());
    }

    public User getUser(String userId) {
        return storageRepository.read(store -> {
            User user = store.getUsers().get(userId);
            if (user == null) {
                throw new ResourceNotFoundException("User not found: " + userId);
            }
            return user;
        });
    }

    public User createUser(CreateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        String trimmedName = request.name().trim();

        return storageRepository.write(store -> {
            boolean duplicateEmail = store.getUsers().values().stream()
                    .anyMatch(u -> u.getEmail().equalsIgnoreCase(normalizedEmail));
            if (duplicateEmail) {
                throw new ConflictException("A user with email '" + normalizedEmail + "' already exists.");
            }

            String id = "usr_" + UUID.randomUUID().toString().substring(0, 8);
            String color = (request.avatarColor() != null && !request.avatarColor().isBlank())
                    ? request.avatarColor().trim()
                    : PALETTE.get(store.getUsers().size() % PALETTE.size());

            User user = new User(id, trimmedName, normalizedEmail, color, Instant.now());
            store.getUsers().put(id, user);
            return user;
        });
    }
}
