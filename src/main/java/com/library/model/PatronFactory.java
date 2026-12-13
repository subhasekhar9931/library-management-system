package com.library.model;

/** Factory pattern: callers pick a {@link PatronType}; the concrete subclass is an implementation detail. */
public final class PatronFactory {
    private PatronFactory() {
    }

    public static Patron create(PatronType type, String id, String name, String email, String phone) {
        return switch (type) {
            case STUDENT -> new StudentPatron(id, name, email, phone);
            case REGULAR -> new RegularPatron(id, name, email, phone);
            case PREMIUM -> new PremiumPatron(id, name, email, phone);
        };
    }
}
