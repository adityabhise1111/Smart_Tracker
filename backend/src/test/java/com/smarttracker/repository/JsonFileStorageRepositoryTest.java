package com.smarttracker.repository;

import com.smarttracker.model.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class JsonFileStorageRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void persistsAndReloadsStateAcrossInstances() {
        Path file = tempDir.resolve("store.json");

        JsonFileStorageRepository repo1 = new JsonFileStorageRepository(file.toString());
        repo1.init();
        repo1.write(store -> {
            store.getUsers().put("u1", new User("u1", "Alice", "alice@example.com", "#10b981", Instant.now()));
            return null;
        });

        JsonFileStorageRepository repo2 = new JsonFileStorageRepository(file.toString());
        repo2.init();
        User loaded = repo2.read(store -> store.getUsers().get("u1"));

        assertThat(loaded).isNotNull();
        assertThat(loaded.getName()).isEqualTo("Alice");
        assertThat(loaded.getEmail()).isEqualTo("alice@example.com");
    }
}
