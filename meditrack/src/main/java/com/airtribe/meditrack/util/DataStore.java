package com.airtribe.meditrack.util;

import com.airtribe.meditrack.exception.InvalidDataException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A small generic in-memory store keyed by normalized ID. */
public final class DataStore<T> {
    private final Map<String, T> items = new HashMap<>();

    public void add(String id, T value) {
        String key = Validator.id(id);
        if (items.putIfAbsent(key, Validator.present(value, "Record")) != null) {
            throw new InvalidDataException("ID already exists: " + key);
        }
    }

    public Optional<T> find(String id) { return Optional.ofNullable(items.get(Validator.id(id))); }
    public List<T> all() { return new ArrayList<>(items.values()); }
    public boolean remove(String id) { return items.remove(Validator.id(id)) != null; }
}
