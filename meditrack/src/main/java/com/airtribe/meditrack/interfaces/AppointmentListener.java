package com.airtribe.meditrack.interfaces;

import com.airtribe.meditrack.entity.Appointment;

/** Observer for appointment status changes. */
@FunctionalInterface
public interface AppointmentListener {
    void changed(Appointment snapshot);
}
