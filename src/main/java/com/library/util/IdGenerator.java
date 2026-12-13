package com.library.util;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;

/** Thread-safe, human readable id generator, e.g. {@code PAT-0001}. */
public final class IdGenerator {
    private static final ConcurrentMap<String, AtomicLong> COUNTERS = new ConcurrentHashMap<>();

    private IdGenerator() {
    }

    public static String next(String prefix) {
        long n = COUNTERS.computeIfAbsent(prefix, p -> new AtomicLong()).incrementAndGet();
        return String.format("%s-%04d", prefix, n);
    }
}
