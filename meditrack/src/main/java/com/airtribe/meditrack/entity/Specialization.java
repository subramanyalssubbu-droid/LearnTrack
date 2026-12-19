package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.util.Validator;
import java.util.Locale;

public enum Specialization {
    GENERAL, CARDIOLOGY, DERMATOLOGY, PEDIATRICS, ORTHOPEDICS, NEUROLOGY;

    public static Specialization parse(String text) {
        try { return valueOf(Validator.required(text, "Specialization").toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException e) { throw new InvalidDataException("Choose a listed specialization.", e); }
    }
}
