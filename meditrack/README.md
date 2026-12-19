# MediTrack: Clinic & Appointment Management System

MediTrack is a Core Java 17 console app for a clinic desk. It manages doctors, patients, appointments, and sample bills. It needs only a JDK, with no framework, database, or external service.

## Quick start

From the project directory, run:

```sh
./run.sh --demo   # seed two doctors, two patients, and one appointment
./run.sh          # start with empty records instead
./test.sh         # manual Java test runner and CLI smoke tests
```

Run one command at a time. Enter `0` from the main menu to exit. See [Setup instructions](docs/Setup_Instructions.md) for Windows PowerShell and IntelliJ IDEA, plus verified setup output.

## What to try in the demo

1. Choose **3 → 4** to list appointments. The sample appointment, `A-001`, is booked for tomorrow at 10:00 in the machine's local time.
2. Choose **4**, enter **A-001**, then choose **2** for a follow-up bill.
3. Choose **5** to view average consultation fees and non-cancelled appointment counts.
4. Choose **6** to export the appointment counts to `build/appointment-counts.csv`.
5. Choose **0** to exit.

Example output from a demo run (selected lines; appointment date changes with the run date):

```text
Choice: Appointment A-001 | Asha Demo (P-001) with Dr. Mira Rao (D-001) | 2026-12-20 10:00 | CONFIRMED
Bill type: Bill for A-001 (FOLLOW_UP) | INR 400.00 + tax 72.00 = 472.00
Choice: Average consultation fee: INR 850.00
Appointments by doctor (excluding cancelled): {D-001=1}
Choice: Exported appointment counts to build/appointment-counts.csv
Choice: Goodbye.
```

In empty mode, create a doctor and patient before booking. Use the returned IDs and provide the appointment start as `YYYY-MM-DD HH:mm` in local time. A slot lasts 30 minutes. An appointment cannot overlap another active slot for the same doctor or patient. Cancellation frees the slot, keeps a history record, and disables billing for that appointment. Standard and follow-up bills use an illustrative tax rate, not a real clinic's billing rules.

## Project layout

```text
src/main/java/com/airtribe/meditrack/
├── Main.java       Console application
├── constants/     Shared configuration
├── entity/        Medical records, billing models and enums
├── service/       Record operations, appointment rules and billing coordination
├── interfaces/    Search, payment and appointment notifications
├── util/          Validation, dates, data storage, IDs, bill creation and CSV export
├── exception/     Invalid input and missing-appointment errors
└── test/          Manual test runner
docs/              Setup, JVM report, design rationale and command output
```

The demo records are synthetic and kept in memory. The CSV export is an aggregate report only; it does not save or restore the clinic records. For implementation details, see [Design decisions](docs/Design_Decisions.md) and [JVM report](docs/JVM_Report.md).
