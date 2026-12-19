package com.airtribe.meditrack;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.entity.*;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.service.*;
import com.airtribe.meditrack.util.DateUtil;
import com.airtribe.meditrack.util.CSVUtil;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

public final class Main {
    private final BufferedReader input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
    private final DoctorService doctors = new DoctorService();
    private final PatientService patients = new PatientService();
    private final Clock clock = Clock.systemDefaultZone();
    private final AppointmentService appointments = new AppointmentService(doctors, patients, clock);

    private static final class EndOfInput extends RuntimeException {
        private static final long serialVersionUID = 1L;
        EndOfInput() { super(null, null, false, false); }
    }

    public static void main(String[] args) {
        if (args.length > 1 || (args.length == 1 && !"--demo".equals(args[0]))) {
            System.err.println("Usage: java com.airtribe.meditrack.Main [--demo]");
            System.exit(2);
        }
        new Main().start(args.length == 1);
    }

    private void start(boolean demo) {
        System.out.println(Constants.APP_NAME + " | Clinic & Appointment Management");
        if (demo) seedDemo();
        appointments.addListener(a -> System.out.println("Notice: " + a.getId() + " is " + a.getStatus() + "."));
        while (true) {
            try {
                System.out.println("\n1 Doctors | 2 Patients | 3 Appointments | 4 Billing | 5 Analytics | 6 Export appointment counts | 0 Exit");
                switch (ask("Choice")) {
                    case "0" -> { System.out.println("Goodbye."); return; }
                    case "1" -> manageDoctors();
                    case "2" -> managePatients();
                    case "3" -> manageAppointments();
                    case "4" -> bill();
                    case "5" -> analytics();
                    case "6" -> exportCounts();
                    default -> throw new InvalidDataException("Choose a listed option.");
                }
            } catch (EndOfInput e) {
                System.out.println("\nGoodbye."); return;
            } catch (InvalidDataException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void seedDemo() {
        Doctor firstDoctor = doctors.add("Dr. Mira Rao", Specialization.GENERAL, new BigDecimal("500.00"));
        doctors.add("Dr. Arjun Sen", Specialization.CARDIOLOGY, new BigDecimal("1200.00"));
        Patient firstPatient = patients.add("Asha Demo", 31, "0000000001");
        patients.add("Rio Demo", 24, "0000000002");
        appointments.schedule(firstPatient.getId(), firstDoctor.getId(),
                LocalDate.now(clock).plusDays(1).atTime(10, 0));
        System.out.println("Demo data loaded (synthetic, in memory).");
    }

    private void manageDoctors() {
        System.out.println("Doctors: 1 Add | 2 Update | 3 Delete | 4 List | 5 Search | 0 Back");
        switch (ask("Choice")) {
            case "0" -> { }
            case "1" -> print(doctors.add(ask("Name"), specialization(), amount("Consultation fee")));
            case "2" -> print(doctors.update(ask("Doctor ID"), ask("Name"), specialization(), amount("Consultation fee")));
            case "3" -> { appointments.deleteDoctor(ask("Doctor ID")); System.out.println("Doctor deleted."); }
            case "4" -> printAll(doctors.list());
            case "5" -> {
                System.out.println("1 ID | 2 Name | 3 Specialization");
                switch (ask("Search by")) {
                    case "1" -> print(doctors.get(ask("Doctor ID")));
                    case "2" -> printAll(doctors.searchByName(ask("Name contains")));
                    case "3" -> printAll(doctors.bySpecialization(specialization()));
                    default -> throw new InvalidDataException("Choose a listed search option.");
                }
            }
            default -> throw new InvalidDataException("Choose a listed option.");
        }
    }

    private void managePatients() {
        System.out.println("Patients: 1 Add | 2 Update | 3 Delete | 4 List | 5 Search | 0 Back");
        switch (ask("Choice")) {
            case "0" -> { }
            case "1" -> print(patients.add(ask("Name"), integer("Age"), ask("Phone")));
            case "2" -> print(patients.update(ask("Patient ID"), ask("Name"), integer("Age"), ask("Phone")));
            case "3" -> { appointments.deletePatient(ask("Patient ID")); System.out.println("Patient deleted."); }
            case "4" -> printAll(patients.list());
            case "5" -> {
                System.out.println("1 ID | 2 Name | 3 Age");
                switch (ask("Search by")) {
                    case "1" -> print(patients.searchPatient(ask("Patient ID")));
                    case "2" -> printAll(patients.searchPatient(ask("Name contains"), false));
                    case "3" -> printAll(patients.searchPatient(integer("Age")));
                    default -> throw new InvalidDataException("Choose a listed search option.");
                }
            }
            default -> throw new InvalidDataException("Choose a listed option.");
        }
    }

    private void manageAppointments() {
        System.out.println("Appointments: 1 Schedule | 2 Find by ID | 3 Cancel | 4 List | 0 Back");
        switch (ask("Choice")) {
            case "0" -> { }
            case "1" -> print(appointments.schedule(ask("Patient ID"), ask("Doctor ID"),
                    DateUtil.parse(ask("Start (YYYY-MM-DD HH:mm, local time)"))));
            case "2" -> print(appointments.get(ask("Appointment ID")));
            case "3" -> print(appointments.cancel(ask("Appointment ID")));
            case "4" -> printAll(appointments.list());
            default -> throw new InvalidDataException("Choose a listed option.");
        }
    }

    private void bill() {
        String id = ask("Appointment ID");
        System.out.println("Bill types: 1 Standard | 2 Follow-up");
        BillType type = switch (ask("Bill type")) {
            case "1" -> BillType.STANDARD;
            case "2" -> BillType.FOLLOW_UP;
            default -> throw new InvalidDataException("Choose bill type 1 or 2.");
        };
        System.out.println(appointments.generateBill(id, type).describe());
    }

    private void analytics() {
        System.out.println("Average consultation fee: INR " + doctors.averageFee());
        System.out.println("Appointments by doctor (excluding cancelled): " + appointments.countByDoctor());
    }

    private void exportCounts() {
        try {
            CSVUtil.writeDoctorCounts(Constants.REPORT_PATH, appointments.countByDoctor());
            System.out.println("Exported appointment counts to " + Constants.REPORT_PATH);
        } catch (IOException e) {
            throw new InvalidDataException("Could not write the appointment counts report.", e);
        }
    }

    private Specialization specialization() {
        System.out.println("Specializations: " + Arrays.toString(Specialization.values()));
        return Specialization.parse(ask("Specialization"));
    }

    private String ask(String label) {
        System.out.print(label + ": ");
        System.out.flush();
        try {
            String line = input.readLine();
            if (line == null) throw new EndOfInput();
            return line.strip();
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    private int integer(String label) {
        try { return Integer.parseInt(ask(label)); }
        catch (NumberFormatException e) { throw new InvalidDataException(label + " must be a whole number.", e); }
    }

    private BigDecimal amount(String label) {
        try { return new BigDecimal(ask(label)); }
        catch (NumberFormatException e) { throw new InvalidDataException(label + " must be a number.", e); }
    }

    private void printAll(List<? extends MedicalEntity> records) {
        if (records.isEmpty()) System.out.println("No records found.");
        else records.forEach(this::print);
    }

    private void print(MedicalEntity entity) { System.out.println(entity.describe()); }
}
