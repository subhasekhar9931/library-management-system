package com.library.util;

import java.util.regex.Pattern;

/** Small argument-validation helpers shared by the domain model. */
public final class Validation {
    private static final Pattern ISBN = Pattern.compile("\\d{9}[\\dX]|\\d{13}");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private Validation() {
    }

    public static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    /** Strips hyphens/spaces, upper-cases and validates ISBN-10 / ISBN-13 shape. */
    public static String normalizeIsbn(String raw) {
        String isbn = requireText(raw, "ISBN").replaceAll("[-\\s]", "").toUpperCase();
        if (!ISBN.matcher(isbn).matches()) {
            throw new IllegalArgumentException("Invalid ISBN: " + raw);
        }
        return isbn;
    }

    public static String requireEmail(String email) {
        String value = requireText(email, "email");
        if (!EMAIL.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid email: " + email);
        }
        return value;
    }

    public static int requireYear(int year) {
        if (year < 0 || year > java.time.Year.now().getValue() + 1) {
            throw new IllegalArgumentException("Invalid publication year: " + year);
        }
        return year;
    }
}
