# Setup instructions

## 1. Install a JDK

Install a Java **JDK 17** (e.g., [Eclipse Temurin](https://adoptium.net/temurin/releases/?version=17)). A Java runtime alone cannot build the project because it may not include `javac`. A newer JDK also works with the provided Java 17 compile target.

Set `JAVA_HOME` to the JDK directory (the parent of its `bin` folder), or ensure the JDK's `bin` is already on `PATH`. Check both tools in a new terminal:

```text
java -version
javac -version
```

On macOS/Linux you may configure the current shell with `export JAVA_HOME="/path/to/jdk-17"` and `export PATH="$JAVA_HOME/bin:$PATH"`. On Windows PowerShell, use `$env:JAVA_HOME = 'C:\Path\To\JDK-17'` and `$env:Path = "$env:JAVA_HOME\bin;$env:Path"` with your installed path. These examples affect only the current shell.

## 2. Build, run and test

Open a terminal at the project root, where `build.sh` is located. No Maven, Gradle or database is required.

**Linux/macOS/Git Bash:**

```sh
./build.sh
./run.sh
./run.sh --demo
./test.sh
```

Run one command at a time. The run commands are interactive; type `0` at the main menu to exit. The test script runs the manual Java runner and two CLI workflows.

**Windows PowerShell (no shell scripts):**

```powershell
New-Item -ItemType Directory -Force build/classes | Out-Null
$sources = @(Get-ChildItem -Recurse -Filter *.java src/main/java | ForEach-Object { $_.FullName })
javac --release 17 -encoding UTF-8 -d build/classes $sources
java -cp build/classes com.airtribe.meditrack.Main --demo
# After exiting the console:
java -cp build/classes com.airtribe.meditrack.test.TestRunner
```

## 3. Run in IntelliJ IDEA

1. Open the project folder, then select **File → Project Structure → Project** and set the project SDK to JDK 17.
2. If the IDE does not detect the sources, right-click `src/main/java` and choose **Mark Directory as → Sources Root**.
3. Open `src/main/java/com/airtribe/meditrack/Main.java`. Use the green arrow beside `main` to run it. Add `--demo` under **Run → Edit Configurations → Program arguments** to start with sample data.
4. Run `com.airtribe.meditrack.test.TestRunner` from its `main` method to run the manual tests in the IDE.

## Captured build evidence

The image below shows captured output from actual JDK version and project test commands on Linux. It is not an IntelliJ screenshot.

![Linux terminal-output capture showing Java and compiler versions and MediTrack's successful tests](images/setup-verification.png)
