package com.smarttracker.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.smarttracker.model.TrackerStore;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Function;

/**
 * File I/O repository persisting TrackerStore as formatted JSON with thread-safe
 * read/write locking and atomic temp-file replacement.
 */
@Repository
public class JsonFileStorageRepository implements StorageRepository {

    private final Path storagePath;
    private final ObjectMapper objectMapper;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private TrackerStore cache;

    public JsonFileStorageRepository(
            @Value("${smarttracker.storage.file:data/store.json}") String storageFile) {
        this.storagePath = Path.of(storageFile).toAbsolutePath().normalize();
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    @PostConstruct
    public void init() {
        lock.writeLock().lock();
        try {
            loadFromDiskLocked();
        } finally {
            lock.writeLock().unlock();
        }
    }

    @Override
    public <T> T read(Function<TrackerStore, T> reader) {
        lock.readLock().lock();
        try {
            if (cache == null) {
                lock.readLock().unlock();
                lock.writeLock().lock();
                try {
                    if (cache == null) {
                        loadFromDiskLocked();
                    }
                    lock.readLock().lock();
                } finally {
                    lock.writeLock().unlock();
                }
            }
            return reader.apply(cache);
        } finally {
            lock.readLock().unlock();
        }
    }

    @Override
    public <T> T write(Function<TrackerStore, T> mutator) {
        lock.writeLock().lock();
        try {
            if (cache == null) {
                loadFromDiskLocked();
            }
            // Work on a defensive JSON copy so failed mutations never corrupt in-memory cache
            TrackerStore workingCopy = deepCopy(cache);
            T result = mutator.apply(workingCopy);
            persistToDiskLocked(workingCopy);
            cache = workingCopy;
            return result;
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void loadFromDiskLocked() {
        try {
            Path parent = storagePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            if (Files.exists(storagePath) && Files.size(storagePath) > 0) {
                cache = objectMapper.readValue(storagePath.toFile(), TrackerStore.class);
            } else {
                cache = new TrackerStore();
                persistToDiskLocked(cache);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to initialize JSON storage at " + storagePath, e);
        }
    }

    private void persistToDiskLocked(TrackerStore store) {
        try {
            Path parent = storagePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tempFile = Files.createTempFile(parent, "store-", ".tmp");
            objectMapper.writeValue(tempFile.toFile(), store);
            try {
                Files.move(tempFile, storagePath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tempFile, storagePath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write JSON storage to " + storagePath, e);
        }
    }

    private TrackerStore deepCopy(TrackerStore source) {
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(source);
            return objectMapper.readValue(bytes, TrackerStore.class);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to copy store state", e);
        }
    }
}
