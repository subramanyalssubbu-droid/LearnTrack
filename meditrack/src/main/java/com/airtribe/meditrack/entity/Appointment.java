package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.util.DateUtil;
import com.airtribe.meditrack.util.Validator;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class Appointment extends MedicalEntity implements Cloneable {
    private Patient patient;
    private Doctor doctor;
    private final LocalDateTime start;
    private AppointmentStatus status;

    public Appointment(String id, Patient patient, Doctor doctor, LocalDateTime start) {
        super(id);
        this.patient = Validator.present(patient, "Patient").clone();
        this.doctor = new Doctor(Validator.present(doctor, "Doctor"));
        this.start = Validator.present(start, "Start time");
        this.status = AppointmentStatus.PENDING;
    }

    public String getPatientId() { return patient.getId(); }
    public String getDoctorId() { return doctor.getId(); }
    public Patient getPatientSnapshot() { return patient.clone(); }
    public Doctor getDoctorSnapshot() { return new Doctor(doctor); }
    public BigDecimal getBookedFee() { return doctor.getConsultationFee(); }
    public LocalDateTime getStart() { return start; }
    public AppointmentStatus getStatus() { return status; }
    public boolean occupiesSlot() { return status != AppointmentStatus.CANCELLED; }

    public void confirm() {
        if (status != AppointmentStatus.PENDING) throw new InvalidDataException("Only a pending appointment can be confirmed.");
        status = AppointmentStatus.CONFIRMED;
    }
    public void cancel() {
        if (status == AppointmentStatus.CANCELLED) throw new InvalidDataException("Appointment is already cancelled.");
        status = AppointmentStatus.CANCELLED;
    }

    @Override public Appointment clone() {
        try {
            Appointment copy = (Appointment) super.clone();
            copy.patient = patient.clone();
            copy.doctor = new Doctor(doctor);
            return copy;
        } catch (CloneNotSupportedException impossible) { throw new AssertionError(impossible); }
    }

    @Override public String describe() {
        return "Appointment " + getId() + " | " + patient.getName() + " (" + getPatientId() + ") with "
                + doctor.getName() + " (" + getDoctorId() + ") | " + DateUtil.format(start) + " | " + status;
    }
}
