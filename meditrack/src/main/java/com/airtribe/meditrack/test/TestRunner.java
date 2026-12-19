package com.airtribe.meditrack.test;

import com.airtribe.meditrack.entity.*;
import com.airtribe.meditrack.exception.AppointmentNotFoundException;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.service.*;
import com.airtribe.meditrack.util.*;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Dependency-free checks; any failure exits with a nonzero process status. */
public final class TestRunner {
    private int checks;
    public static void main(String[] args) throws Exception {
        TestRunner runner = new TestRunner();
        runner.run();
        System.out.println("MediTrack manual tests passed (" + runner.checks + " checks).");
    }

    private void run() throws Exception {
        var fixed = Clock.fixed(Instant.parse("2040-05-01T08:00:00Z"), ZoneOffset.UTC);
        var time = LocalDateTime.parse("2040-05-01T10:00:00");
        var doctors = new DoctorService();
        var patients = new PatientService();
        var appointments = new AppointmentService(doctors, patients, fixed);
        var events = new ArrayList<AppointmentStatus>();
        appointments.addListener(a -> events.add(a.getStatus()));
        appointments.addListener(a -> { if (a.getStatus() == AppointmentStatus.CONFIRMED) a.cancel(); });

        Doctor d = doctors.add("Dr. Demo One", Specialization.GENERAL, new BigDecimal("500.00"));
        Doctor e = doctors.add("Dr. Demo Two", Specialization.CARDIOLOGY, new BigDecimal("1200.00"));
        Patient p = patients.add("Alex Demo", 31, "0000000001");
        Patient q = patients.add("Taylor Demo", 24, "0000000002");

        equal(2, doctors.list().size(), "doctor list");
        equal(2, patients.list().size(), "patient list");
        equal(d.getId(), doctors.searchByName("DEMO ONE").get(0).getId(), "doctor name");
        equal(e.getId(), doctors.bySpecialization(Specialization.CARDIOLOGY).get(0).getId(), "specialization");
        equal(new BigDecimal("850.00"), doctors.averageFee(), "doctor average fee");
        equal(p, patients.searchPatient(p.getId().toLowerCase(java.util.Locale.ROOT)), "patient ID");
        equal(p, patients.searchPatient("demo", false).get(0), "patient substring");
        equal(List.of(q), patients.searchPatient("TAYLOR DEMO", true), "patient exact name");
        equal(List.of(q), patients.searchPatient(24), "patient age");
        expect(InvalidDataException.class, () -> patients.add("Invalid", 131, "000"), "invalid age");
        expect(InvalidDataException.class, () -> doctors.add("", Specialization.GENERAL, BigDecimal.TEN), "blank doctor name");
        expect(InvalidDataException.class, () -> doctors.update(d.getId(), "Not committed", Specialization.GENERAL, new BigDecimal("1.001")), "invalid fee");
        equal(d.getName(), doctors.get(d.getId()).getName(), "invalid update leaves original intact");
        expect(InvalidDataException.class, () -> DateUtil.parse("2040-02-30 10:00"), "invalid date");
        equal(time, DateUtil.parse(DateUtil.format(time)), "date formatting round-trip");
        expect(InvalidDataException.class, () -> appointments.schedule(p.getId(), d.getId(), time.minusHours(3)), "past appointment");

        Appointment a = appointments.schedule(p.getId(), d.getId(), time);
        equal(AppointmentStatus.CONFIRMED, a.getStatus(), "appointment confirmed");
        equal(AppointmentStatus.CONFIRMED, appointments.get(a.getId()).getStatus(), "observer works on copy");
        equal(List.of(AppointmentStatus.CONFIRMED), events, "first observer event");
        expect(InvalidDataException.class, () -> appointments.schedule(q.getId(), d.getId(), time.plusMinutes(29)), "doctor overlap");
        expect(InvalidDataException.class, () -> appointments.schedule(p.getId(), e.getId(), time), "patient overlap");
        equal(time.plusMinutes(30), appointments.schedule(q.getId(), d.getId(), time.plusMinutes(30)).getStart(), "touching slots allowed");
        equal(Map.of(d.getId(), 2L), appointments.countByDoctor(), "stream counts");
        expect(InvalidDataException.class, () -> appointments.deleteDoctor(d.getId()), "doctor with booking protected");
        expect(InvalidDataException.class, () -> appointments.deletePatient(p.getId()), "patient with booking protected");
        expect(AppointmentNotFoundException.class, () -> appointments.get("A-999"), "specific missing lookup");

        Doctor updated = doctors.update(d.getId(), "Dr. Changed", Specialization.ORTHOPEDICS, BigDecimal.TEN);
        equal("Dr. Changed", doctors.get(d.getId()).getName(), "doctor update");
        equal(Specialization.ORTHOPEDICS, updated.getSpecialization(), "doctor new specialization");
        Patient changed = patients.update(p.getId(), "Alex Updated", 32, "0000000011");
        equal("Alex Updated", patients.get(p.getId()).getName(), "patient update");
        equal("0000000011", changed.getPhone(), "changed contact");
        equal("Alex Demo", appointments.get(a.getId()).getPatientSnapshot().getName(), "patient booking snapshot");
        equal(new BigDecimal("500.00"), appointments.get(a.getId()).getBookedFee(), "booked fee snapshot");

        Patient clone = changed.clone();
        clone.setPhone("0000000099");
        equal("0000000011", changed.getPhone(), "clone has independent mutable phone");
        Appointment copied = a.clone();
        copied.cancel();
        equal(AppointmentStatus.CONFIRMED, a.getStatus(), "cloned appointment has independent status");
        Patient externalSnapshot = copied.getPatientSnapshot();
        externalSnapshot.setPhone("0000000098");
        equal("0000000001", copied.getPatientSnapshot().getPhone(), "appointment's patient cannot be changed through getter");

        BillSummary regular = appointments.generateBill(a.getId(), BillType.STANDARD);
        BillSummary follow = appointments.generateBill(a.getId(), BillType.FOLLOW_UP);
        equal(new BigDecimal("590.00"), regular.total(), "standard total");
        equal(new BigDecimal("90.00"), regular.tax(), "standard tax");
        equal(new BigDecimal("472.00"), follow.total(), "follow-up total");
        equal(new BigDecimal("72.00"), follow.tax(), "follow-up tax");
        equal(AppointmentStatus.CANCELLED, appointments.cancel(a.getId()).getStatus(), "cancel");
        equal(AppointmentStatus.CANCELLED, events.get(events.size() - 1), "cancel notification");
        expect(InvalidDataException.class, () -> appointments.generateBill(a.getId(), BillType.STANDARD), "cancelled not billable");
        expect(InvalidDataException.class, () -> appointments.cancel(a.getId()), "duplicate cancellation rejected");
        equal(Map.of(d.getId(), 1L), appointments.countByDoctor(), "cancelled excluded from analytics");
        appointments.deletePatient(p.getId());
        expect(InvalidDataException.class, () -> patients.get(p.getId()), "patient deletion");
        equal("Alex Demo", appointments.get(a.getId()).getPatientSnapshot().getName(), "historical cancelled record remains");
        appointments.deleteDoctor(e.getId());
        expect(InvalidDataException.class, () -> doctors.get(e.getId()), "doctor deletion");

        DataStore<String> store = new DataStore<>();
        store.add("key", "value");
        equal("value", store.find("KEY").orElseThrow(), "generic datastore lookup");
        expect(InvalidDataException.class, () -> store.add("KEY", "other"), "generic datastore uniqueness");
        equal(true, IdGenerator.eager() == IdGenerator.eager(), "eager singleton");
        equal(true, IdGenerator.lazy() == IdGenerator.lazy(), "lazy singleton");
        Path csv = Files.createTempFile("meditrack-test", ".csv");
        try {
            CSVUtil.writeDoctorCounts(csv, appointments.countByDoctor());
            equal(List.of("doctorId,appointmentCount", "\"" + d.getId() + "\",1"),
                    Files.readAllLines(csv), "aggregate CSV export");
        } finally { Files.deleteIfExists(csv); }
    }

    private void equal(Object expected, Object actual, String label) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(label + ": expected " + expected + " but got " + actual);
        }
        checks++;
    }
    private void expect(Class<? extends Throwable> expected, Runnable test, String label) {
        try { test.run(); }
        catch (RuntimeException e) {
            if (!expected.isInstance(e)) throw new AssertionError(label + ": wrong exception", e);
            checks++;
            return;
        }
        throw new AssertionError(label + ": expected " + expected.getSimpleName());
    }
}
