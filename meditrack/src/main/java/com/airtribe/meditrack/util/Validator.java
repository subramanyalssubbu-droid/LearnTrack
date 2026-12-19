package com.airtribe.meditrack.util;

import com.airtribe.meditrack.exception.InvalidDataException;
import java.math.BigDecimal;
import java.util.Locale;

public final class Validator {
    private Validator() { }

    public static String required(String text, String field) {
        if (text == null || text.isBlank()) throw new InvalidDataException(field + " is required.");
        return text.strip();
    }

    public static String id(String text) { return required(text, "ID").toUpperCase(Locale.ROOT); }

    public static int age(int age) {
        if (age < 0 || age > 130) throw new InvalidDataException("Age must be 0 to 130.");
        return age;
    }

    public static BigDecimal fee(BigDecimal fee) {
        if (fee == null || fee.signum() < 0 || fee.stripTrailingZeros().scale() > 2
                || fee.compareTo(new BigDecimal("10000000")) > 0) {
            throw new InvalidDataException("Fee must be 0 to 10000000, with at most two decimal places.");
        }
        return fee.setScale(2);
    }

    public static <T> T present(T value, String field) {
        if (value == null) throw new InvalidDataException(field + " is required.");
        return value;
    }
}
