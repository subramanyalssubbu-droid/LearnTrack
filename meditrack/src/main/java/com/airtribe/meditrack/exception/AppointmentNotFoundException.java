package com.airtribe.meditrack.exception;

public final class AppointmentNotFoundException extends InvalidDataException {
    private static final long serialVersionUID = 1L;

    public AppointmentNotFoundException(String id) { super("Appointment not found: " + id); }
}
