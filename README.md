# Task Book

A Java to-do list for the terminal: add, list, complete and delete tasks, saved to a CSV file at every change, with clear messages for a missing file or a broken line, its own exception class and JUnit tests.

**Built for:** Workora Java Development, Task 4 (File-Based Task Manager)

![The program running in a terminal](screenshot.png)

## What it does

- Commands to add, list, complete and delete tasks; every change is saved to `tasks.csv` immediately.
- Starts from the sample file and skips each broken line with a message explaining the problem and its line number.
- A missing file is handled safely without crashing the application, and the original sample file is never changed.
- Uses its own checked exception, `InvalidTaskException`, for invalid task data.
- Includes JUnit tests for reading, saving, adding, completing and deleting tasks.

## Build and run it

You need a JDK (Java Development Kit), version 17 or newer.

1. Compile the project:

   ```bash
   javac -d out *.java
   ```

2. Run the application:

   ```bash
   java -cp out TaskBook
   ```

3. Available commands:

   - `list` – Display all tasks.
   - `add` – Add a new task.
   - `done 3` – Mark task 3 as completed.
   - `delete 3` – Delete task 3.
   - `quit` – Exit the application.

## How I checked it

- `java -cp out Check` – All **15 of 15 checks passed**.
- Tested adding, listing, completing and deleting tasks manually.
- Tested invalid commands, empty titles, invalid dates and nonexistent task IDs.
- Restarted the application to verify that changes were correctly saved and loaded from `tasks.csv`.

![Basic checks passing](screenshot-checks.png)

## Running the tests

The project uses JUnit Platform Console Standalone 6.1.3.

1. Download `junit-platform-console-standalone-6.1.3.jar` from [Maven Central](https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/6.1.3/junit-platform-console-standalone-6.1.3.jar).
2. Create a `lib` folder in the project directory and place the downloaded JAR file inside it.
3. Compile the project and JUnit test:

   ```bash
   javac -d out -cp "lib/junit-platform-console-standalone-6.1.3.jar" *.java test/TaskManagerTest.java
   ```

4. Execute the tests:

   ```bash
   java -jar lib/junit-platform-console-standalone-6.1.3.jar execute -cp out -c TaskManagerTest
   ```

**Test results:** All 8 tests passed successfully, with 0 failures.

![JUnit tests passing](screenshot-junit.png)

## Files and errors

The application initially reads tasks from `java_tasks_sample_v1.csv` and saves all changes to `tasks.csv`. The original sample file remains unchanged. If the task file is missing, the application handles the situation without crashing. If a CSV line contains invalid data, that line is skipped and a message explains the problem and identifies its line number. Valid tasks continue to load normally.

## What this project taught me

This project helped me understand Java file handling, CSV parsing, checked exceptions and working with collections such as Lists and Sets. I also learned how to write JUnit tests using assertions like `assertEquals`, `assertTrue` and `assertThrows`. Testing invalid inputs and verifying that data persists after restarting the application helped me understand how to build more reliable Java programs.`