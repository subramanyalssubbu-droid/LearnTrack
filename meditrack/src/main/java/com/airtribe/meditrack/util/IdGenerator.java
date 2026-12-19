package com.airtribe.meditrack.util;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Utility for demonstration IDs. Counters are in memory for each process. */
public final class IdGenerator {
    private static final IdGenerator EAGER = new IdGenerator();
    private final Map<String, AtomicInteger> counters = new ConcurrentHashMap<>();

    private IdGenerator() { }

    private static final class LazyHolder {
        private static final IdGenerator INSTANCE = new IdGenerator();
    }

    public static IdGenerator eager() { return EAGER; }
    public static IdGenerator lazy() { return LazyHolder.INSTANCE; }

    public String next(String prefix) {
        String key = Validator.id(prefix);
        int sequence = counters.computeIfAbsent(key, ignored -> new AtomicInteger()).incrementAndGet();
        return String.format(Locale.ROOT, "%s-%03d", key, sequence);
    }
}
