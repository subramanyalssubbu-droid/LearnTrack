package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.*;
import com.airtribe.meditrack.exception.AppointmentNotFoundException;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.interfaces.AppointmentListener;
import com.airtribe.meditrack.interfaces.Payable;
import com.airtribe.meditrack.util.BillFactory;
import com.airtribe.meditrack.util.DataStore;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class AppointmentService {
    public static final int SLOT_MINUTES = 30;
    private final DataStore<Appointment> store = new DataStore<>();
    private final List<AppointmentListener> listeners = new ArrayList<>();
    private final DoctorService doctors;
    private final PatientService patients;
    private final Clock clock;

    public AppointmentService(DoctorService doctors, PatientService patients, Clock clock) {
        this.doctors = Validator.present(doctors, "Doctors store");
        this.patients = Validator.present(patients, "Patients store");
        this.clock = Validator.present(clock, "Clinic clock");
    }

    public void addListener(AppointmentListener listener) {
        listeners.add(Validator.present(listener, "Appointment listener"));
    }

    public Appointment schedule(String patientId, String doctorId, LocalDateTime start) {
        Validator.present(start, "Start time");
        if (!start.isAfter(LocalDateTime.now(clock))) throw new InvalidDataException("Choose a future appointment time.");
        Patient patient = patients.get(patientId);
        Doctor doctor = doctors.get(doctorId);
        boolean conflict = store.all().stream().filter(Appointment::occupiesSlot)
                .filter(a -> a.getDoctorId().equals(doctor.getId()) || a.getPatientId().equals(patient.getId()))
                .anyMatch(a -> start.isBefore(a.getStart().plusMinutes(SLOT_MINUTES))
                        && a.getStart().isBefore(start.plusMinutes(SLOT_MINUTES)));
        if (conflict) throw new InvalidDataException("Doctor or patient already has an overlapping appointment.");
        Appointment appointment = new Appointment(IdGenerator.lazy().next("A"), patient, doctor, start);
        appointment.confirm();
        store.add(appointment.getId(), appointment);
        publish(appointment);
        return appointment.clone();
    }

    public Appointment get(String id) { return require(id).clone(); }
    public List<Appointment> list() {
        return store.all().stream().sorted(Comparator.comparing(Appointment::getStart).thenComparing(Appointment::getId))
                .map(Appointment::clone).toList();
    }
    public Appointment cancel(String id) {
        Appointment appointment = require(id);
        appointment.cancel();
        publish(appointment);
        return appointment.clone();
    }
    public BillSummary generateBill(String id, BillType billType) {
        Appointment appointment = require(id);
        if (appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new InvalidDataException("Only confirmed appointments can be billed.");
        }
        Payable bill = BillFactory.create(billType, appointment.getId(), appointment.getBookedFee());
        return bill.generateBill();
    }

    public void deleteDoctor(String id) {
        String normalized = Validator.id(id);
        if (hasCurrentAppointment(normalized, true)) throw new InvalidDataException("Cancel the doctor's upcoming appointments first.");
        doctors.delete(normalized);
    }
    public void deletePatient(String id) {
        String normalized = Validator.id(id);
        if (hasCurrentAppointment(normalized, false)) throw new InvalidDataException("Cancel the patient's upcoming appointments first.");
        patients.delete(normalized);
    }
    public Map<String, Long> countByDoctor() {
        Map<String, Long> counts = store.all().stream().filter(Appointment::occupiesSlot)
                .collect(Collectors.groupingBy(Appointment::getDoctorId, TreeMap::new, Collectors.counting()));
        return java.util.Collections.unmodifiableMap(counts);
    }

    private boolean hasCurrentAppointment(String id, boolean doctor) {
        LocalDateTime now = LocalDateTime.now(clock);
        return store.all().stream().filter(Appointment::occupiesSlot)
                .filter(a -> a.getStart().plusMinutes(SLOT_MINUTES).isAfter(now))
                .anyMatch(a -> id.equals(doctor ? a.getDoctorId() : a.getPatientId()));
    }

    private Appointment require(String id) {
        return store.find(id).orElseThrow(() -> new AppointmentNotFoundException(Validator.id(id)));
    }

    private void publish(Appointment appointment) {
        for (AppointmentListener listener : List.copyOf(listeners)) listener.changed(appointment.clone());
    }
}
