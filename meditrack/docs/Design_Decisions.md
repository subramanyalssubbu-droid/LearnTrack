# Design decisions

## Structure

The console parses input and formats results; it does not own the clinic records. Doctor and patient services handle their respective CRUD/search operations. The appointment service coordinates the two services, owns booking rules and schedules, and creates bill summaries. Each uses a generic `DataStore<T>` with records indexed by ID. An in-memory design keeps setup small and gives each run a clean state.

- **Inheritance and abstraction:** `MedicalEntity` gives medical records a common ID and an abstract `describe()` method. `Person` adds shared person information; `Doctor` and `Patient` inherit from it. The console can call `describe()` through a `MedicalEntity` reference without inspecting which subclass it received.
- **Encapsulation:** Private fields are accessed through validated constructors, mutators, and getters. `Validator` centralizes reusable checks. Doctor and patient services return defensive copies of mutable records.
- **Overloading:** `searchPatient(String id)`, `searchPatient(String name, boolean exact)`, and `searchPatient(int age)` distinguish searches by their parameter lists. The name overload supports case-insensitive exact or partial matching.
- **Interfaces:** `Searchable` provides a shared name search contract; `Payable` is the bill-generation contract; `AppointmentListener` represents a listener. Java reserves `interface` as a keyword, so the package is named `interfaces`.
- **Deep copy:** A `Patient` clone gets its own mutable contact object. An `Appointment` clone gets its own nested mutable patient snapshot. Immutable values can safely be shared. Defensive copying prevents reads and listeners from silently mutating stored records.
- **Immutability:** `BillSummary` has final data and no setters. Its values, including `BigDecimal` prices, are immutable.
- **Enums and exceptions:** Specialization, appointment status and bill type are bounded choices. Invalid input and missing appointments get explicit errors; the menu reports recoverable errors and accepts the next choice.

## Booking and billing

Appointments use local clinic times and fixed 30-minute slots. An appointment must start in the future and cannot overlap another active reservation for the same doctor **or** patient. A cancelled appointment is kept for history and no longer consumes a slot. The console prevents deleting doctors or patients with a current/upcoming booking until it is cancelled.

The appointment takes a snapshot of the doctor's fee on booking, so later fee edits do not change existing bills. Standard and follow-up billing share a contract but supply different charge calculations. Follow-up uses a 20% fee reduction before the example 18% tax. `BigDecimal` avoids binary floating-point rounding for currency. These rates demonstrate arithmetic only and are not healthcare tax or billing guidance.

## Implemented bonus categories

| Category | Demonstration |
| --- | --- |
| Design patterns | Singleton ID generation (eager and lazy variants); Factory selects the bill implementation while the service uses the `Payable` interface; Observer announces appointment confirmation and cancellation in the console |
| Streams and lambdas | Filter doctors by specialization, calculate average consultation fees, and group non-cancelled appointment counts by doctor |

The app can write a CSV of aggregate appointment counts using try-with-resources; it does not persist or reload clinic records. There is no AI service, database, concurrent scheduler, or deployment. Demo records are synthetic. This is a Java teaching application, not a production clinic system.

## Verification

The manual runner uses project classes directly to exercise normal and invalid operations. The shell test also drives the real menu with scripted input. See [Setup instructions](Setup_Instructions.md) for commands and captured output.
