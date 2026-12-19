# How MediTrack runs on the JVM

## JDK, runtime, and bytecode

The **JDK** contains the runtime plus development tools such as `javac` (compiler), `java` (launcher), and `javap` (class-file disassembler). The **JRE** means the environment needed to run Java code: a JVM and Java runtime libraries. Modern JDK distributions already provide the runtime; a separate runtime-only installation is not needed here. The **JVM** is the abstract machine that executes class files.

`build.sh` runs `javac --release 17` to compile the source files into Java 17-compatible class files in `build/classes`. A class file contains bytecode and supporting metadata, not instructions for only one CPU. The launcher finds `com.airtribe.meditrack.Main` on the classpath and runs its `main` method.

## Class loading

Class loaders locate class definitions when needed. The application class loader can find MediTrack classes on the supplied classpath; core Java classes such as `java.lang.String` come from the platform runtime. The JVM lifecycle proceeds through loading, linking, and initialization. Linking verifies a class file, prepares its static fields with default values, and resolves symbolic references as needed. Initialization executes class initialization code, including static field initializers and static blocks, before qualifying first uses. The project uses an explicit static block to initialize application constants.

## Runtime data areas

| Area | Purpose | MediTrack example |
| --- | --- | --- |
| Heap | Shared area for object and array allocation; reclaimed by garbage collection | Patient, Doctor and Appointment objects and their backing collections |
| JVM stack | Per-thread stack of frames; each frame includes local variables and an operand stack | The `schedule` frame has argument values and local references to a patient and doctor |
| Method area | Shared logical area for per-class structures, runtime constant pools, and method code | Class-level information and method code for `AppointmentService`; the specification does not require one particular memory layout |
| Program counter (PC) register | Each thread's current JVM instruction while executing a non-native method | As the console thread moves through the bytecode for `main`, its PC follows the instruction being executed; it is undefined in native methods |
| Native method stacks | Optional implementation support for native methods | Platform runtime code can use native facilities for tasks such as terminal I/O |

A reference in a local variable can point to an object on the heap. The entire object is not necessarily stored in that local variable.

## Execution engine: interpreter vs. JIT

An interpreter can execute the bytecode without first translating the entire app into native code. It helps start the app quickly. A just-in-time compiler (JIT) translates frequently executed code into optimized machine instructions at runtime and may use execution profiles to choose optimizations. HotSpot can combine interpretation and tiered compilation. How and when it does so is implementation-specific; the project does not assume a particular method will become hot enough to compile.

## Write once, run anywhere

The same compiled class files can run on platforms offering a compatible Java 17+ JVM and the required standard Java APIs. The scripts are shell conveniences, not a requirement of the Java code; Windows PowerShell equivalents are in [Setup instructions](Setup_Instructions.md). Terminal behavior, filesystem permissions and the machine's local time zone may still differ.

## References

- [The Java Virtual Machine Specification: runtime data areas and instructions](https://docs.oracle.com/javase/specs/jvms/se17/html/jvms-2.html)
- [The Java Virtual Machine Specification: loading, linking, and initializing](https://docs.oracle.com/javase/specs/jvms/se17/html/jvms-5.html)
- [Oracle Java 17: HotSpot performance and tiered compilation](https://docs.oracle.com/en/java/javase/17/vm/java-hotspot-virtual-machine-performance-enhancements.html)
