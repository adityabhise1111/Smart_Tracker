package com.smarttracker.repository;

import com.smarttracker.model.TrackerStore;

import java.util.function.Function;

/**
 * Abstraction for persistent storage of the tracker state.
 */
public interface StorageRepository {
    <T> T read(Function<TrackerStore, T> reader);

    <T> T write(Function<TrackerStore, T> mutator);
}
