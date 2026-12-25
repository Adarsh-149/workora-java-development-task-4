// Check.java: checks your code the way a reviewer would.
//
// javac builds it together with your code. Run it in this folder:
//
//     javac -d out *.java
//     java -cp out Check
//
// Each line says PASS or FAIL, and a FAIL line says what came back instead. Build again after every change:
// the checks run the code from your last build. They type into your methods and read what they print, and
// checks that save files use temporary files, so your own files stay as they are. You do not need to
// change this file.

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.nio.file.NoSuchFileException;
import java.time.LocalDate;
import java.util.Arrays;

public class Check {
    static final int SECONDS = 10;                  // the most time one check may take
    static int passed = 0;
    static int failed = 0;
    static final List<Path> temporary = new ArrayList<>();

    // ---------------------------------------------------------------- what a check can report
    static class Failed extends RuntimeException {
        Failed(String message) {
            super(message);
        }
    }

    interface Body {
        void run() throws Exception;
    }

    static void expect(boolean ok, String message) {
        if (!ok) throw new Failed(message);
    }

    // expectSame(what, expected, actual): a FAIL line that shows both values
    static void expectSame(String what, Object expected, Object actual) {
        boolean same = expected == null ? actual == null
                : expected instanceof Double && actual instanceof Double
                        ? Math.abs((Double) expected - (Double) actual) < 1e-9
                        : expected.equals(actual);
        if (!same) throw new Failed(what + " gave " + show(actual) + ", expected " + show(expected));
    }

    // expectThrows(what, kind, body): body must throw kind (or a subclass); gives back what it threw
    static <T extends Throwable> T expectThrows(String what, Class<T> kind, Body body) throws Exception {
        try {
            body.run();
        } catch (Throwable thrown) {
            if (isTodo(thrown)) throw (RuntimeException) thrown;
            if (kind.isInstance(thrown)) return kind.cast(thrown);
            throw new Failed(what + " threw " + thrown.getClass().getSimpleName() + " (" + thrown.getMessage()
                    + "), expected " + kind.getSimpleName());
        }
        throw new Failed(what + " threw nothing, expected " + kind.getSimpleName());
    }

    // ---------------------------------------------------------------- how values look in a FAIL line
    static String show(Object value) {
        if (value == null) return "null";
        if (value instanceof String) {
            String text = (String) value;
            if (text.length() > 300) text = text.substring(0, 300) + " (and more)";
            return "\"" + text.replace("\n", "\\n").replace("\t", "\\t").replace("\"", "\\\"") + "\"";
        }
        if (value instanceof Character) return "'" + value + "'";
        if (value instanceof Collection) {
            List<String> parts = new ArrayList<>();
            for (Object item : (Collection<?>) value) parts.add(show(item));
            return "[" + String.join(", ", parts) + "]";
        }
        if (value instanceof Map) {
            List<String> parts = new ArrayList<>();
            for (Map.Entry<?, ?> e : ((Map<?, ?>) value).entrySet()) {
                parts.add(show(e.getKey()) + "=" + show(e.getValue()));
            }
            return "{" + String.join(", ", parts) + "}";
        }
        return String.valueOf(value);
    }

    // ---------------------------------------------------------------- typing in and reading what is printed
    // typing("85", "92"): a Scanner that reads those lines, as if a person typed them and pressed Enter
    static Scanner typing(String... lines) {
        StringBuilder text = new StringBuilder();
        for (String line : lines) text.append(line).append('\n');
        return new Scanner(text.toString());
    }

    // A screen to print on: pass screen.out where your method takes a PrintStream, then read screen.text()
    static final class Screen {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        final PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);

        String text() {
            return bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }

    // A temporary file with these lines (deleted at the end), for checks that read or save files
    static Path tempFile(String suffix, String... lines) throws Exception {
        Path file = Files.createTempFile("check-temp-", suffix);
        Files.write(file, List.of(lines), StandardCharsets.UTF_8);
        temporary.add(file);
        return file;
    }

    static Path tempPath(String suffix) throws Exception {
        Path file = tempFile(suffix);
        Files.delete(file);
        return file;
    }

    // ---------------------------------------------------------------- running one check
    static boolean isTodo(Throwable thrown) {
        return thrown instanceof UnsupportedOperationException && thrown.getMessage() != null
                && thrown.getMessage().startsWith("TODO ");
    }

    static String where(Throwable thrown) {
        for (StackTraceElement frame : thrown.getStackTrace()) {
            String file = frame.getFileName();
            if (file != null && !file.equals("Check.java") && frame.getClassName().indexOf('.') < 0
                    && frame.getLineNumber() > 0) {
                return " at " + file + ":" + frame.getLineNumber();
            }
        }
        return "";
    }

    static String explain(Throwable thrown) {
        if (thrown instanceof Failed) return thrown.getMessage();
        if (isTodo(thrown)) return "not written yet: " + thrown.getMessage();
        if (thrown instanceof NoSuchElementException && String.valueOf(thrown.getMessage()).contains("No line")
                || thrown instanceof NoSuchElementException && thrown.getMessage() == null) {
            return "kept reading after the typed lines ran out" + where(thrown)
                    + ": does it ask again forever, or read one line too many?";
        }
        String message = thrown.getMessage() == null ? "" : ": " + thrown.getMessage();
        return "threw " + thrown.getClass().getSimpleName() + message + where(thrown);
    }

    static final ExecutorService worker = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        return thread;
    });

    static void check(String name, Body body) {
        Future<?> running = worker.submit(() -> {
            body.run();
            return null;
        });
        String problem = null;
        try {
            running.get(SECONDS, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            running.cancel(true);
            problem = "took more than " + SECONDS + " seconds: is there a loop that never ends?";
        } catch (ExecutionException e) {
            problem = explain(e.getCause());
        } catch (InterruptedException e) {
            problem = "was stopped";
        }
        if (problem == null) {
            passed++;
            System.out.println("  PASS  " + name);
        } else {
            failed++;
            System.out.println("  FAIL  " + name);
            for (String line : problem.split("\n")) System.out.println("        " + line);
        }
    }

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.US);              // 2.50, not 2,50, whatever the computer's language
        System.out.println("Checking Task Book");
        System.out.println();
        all();
        System.out.println();
        System.out.println(passed + " of " + (passed + failed) + " checks passed.");
        for (Path file : temporary) Files.deleteIfExists(file);
        System.exit(0);
    }

    static void all() throws Exception {
        check("Task, Priority, and reading a date and a priority work as given (done for you)", () -> {
            expectSame("TaskFile.date(\"2026-12-10\")", LocalDate.of(2026, 12, 10), TaskFile.date("2026-12-10"));
            expectSame("TaskFile.priority(\"low\")", Priority.LOW, TaskFile.priority("low"));
            Task task = new Task(3, "Read chapter 4 of the DBMS notes", LocalDate.of(2026, 12, 12), Priority.MEDIUM, false);
            expect(task.toString().endsWith("Read chapter 4 of the DBMS notes"), "toString gave " + show(task.toString()));
        });

        check("InvalidTaskException is a checked exception that keeps its message (TODO 1)", () -> {
            expect(Exception.class.isAssignableFrom(InvalidTaskException.class)
                    && !RuntimeException.class.isAssignableFrom(InvalidTaskException.class),
                    "InvalidTaskException should extend Exception, not RuntimeException");
            expectSame("new InvalidTaskException(\"The title cannot be empty.\").getMessage()",
                    "The title cannot be empty.", new InvalidTaskException("The title cannot be empty.").getMessage());
        });

        check("parse reads a good line, to do or done (TODO 2)", () -> {
            Task task = TaskFile.parse("1,Revise Java collections,2026-12-10,HIGH,PENDING");
            expectSame("its id", 1, task.getId());
            expectSame("its title", "Revise Java collections", task.getTitle());
            expectSame("its due date", LocalDate.of(2026, 12, 10), task.getDue());
            expectSame("its priority", Priority.HIGH, task.getPriority());
            expectSame("isDone() for PENDING", false, task.isDone());
            expectSame("isDone() for \" 2 , Submit lab record , 2026-12-11 , HIGH , DONE \"", true,
                    TaskFile.parse(" 2 , Submit lab record , 2026-12-11 , HIGH , DONE ").isDone());
        });

        check("parse turns down each kind of broken line, and says why (TODO 2)", () -> {
            String[][] cases = {
                {"13,Prepare viva notes,2026-12-21,HIGH", "expected 5 values, found 4"},
                {"14,Book the seminar hall,2026-13-05,MEDIUM,PENDING", "not a real date: 2026-13-05"},
                {"abc,Buy notebooks,2026-12-22,LOW,PENDING", "the id is not a whole number: abc"},
                {"0,Buy notebooks,2026-12-22,LOW,PENDING", "the id must be 1 or more: 0"},
                {"16,Clean the desk,2026-12-23,URGENT,PENDING", "unknown priority: URGENT"},
                {"17,,2026-12-23,LOW,PENDING", "the title is empty"},
                {"18,Clean the desk,2026-12-23,LOW,FINISHED", "unknown status: FINISHED"},
            };
            for (String[] c : cases) {
                InvalidTaskException e = expectThrows("parse(" + show(c[0]) + ")", InvalidTaskException.class,
                        () -> TaskFile.parse(c[0]));
                expect(e.getMessage() != null && e.getMessage().startsWith(c[1]),
                        "parse(" + show(c[0]) + ") said " + show(e.getMessage()) + ", expected " + show(c[1]));
            }
        });

        check("toLine writes a task the way parse reads it (TODO 3)", () -> {
            Task task = new Task(7, "Prepare slides for the seminar", LocalDate.of(2026, 12, 15), Priority.HIGH, false);
            expectSame("toLine of a task to do", "7,Prepare slides for the seminar,2026-12-15,HIGH,PENDING",
                    TaskFile.toLine(task));
            task.markDone();
            expectSame("toLine of a done task", "7,Prepare slides for the seminar,2026-12-15,HIGH,DONE",
                    TaskFile.toLine(task));
        });

        check("load reads the 12 good tasks of the sample, with a message for each broken line (TODO 4)", () -> {
            Path sample = Path.of("java_tasks_sample_v1.csv");
            expect(Files.exists(sample), "java_tasks_sample_v1.csv is not in this folder: copy it back from the kit");
            TaskFile.Loaded loaded = TaskFile.load(sample);
            expectSame("the number of tasks", 12, loaded.tasks().size());
            expectSame("the first task's title", "Revise Java collections", loaded.tasks().get(0).getTitle());
            expectSame("the problems", List.of("Line 6: expected 5 values, found 4", "Line 10: not a real date: 2026-13-05",
                    "Line 17: the id is not a whole number: abc",
                    "Line 18: unknown priority: URGENT (use HIGH, MEDIUM or LOW)"), loaded.problems());
        });

        check("load: a number that comes twice is a problem, and a missing file throws (TODO 4)", () -> {
            Path file = tempFile(".csv", TaskFile.HEADER, "1,Revise Java collections,2026-12-10,HIGH,PENDING",
                    "1,Submit lab record,2026-12-11,HIGH,DONE");
            TaskFile.Loaded loaded = TaskFile.load(file);
            expectSame("the number of tasks", 1, loaded.tasks().size());
            expectSame("the problems", List.of("Line 3: task 1 is in the file twice"), loaded.problems());
            Path missing = tempPath(".csv");
            expectThrows("load of a file that is not there", NoSuchFileException.class, () -> TaskFile.load(missing));
        });

        check("save writes the column names and every task, and load reads them back (TODO 5)", () -> {
            Path file = tempPath(".csv");
            List<Task> tasks = List.of(
                    new Task(1, "Revise Java collections", LocalDate.of(2026, 12, 10), Priority.HIGH, false),
                    new Task(2, "Submit lab record", LocalDate.of(2026, 12, 11), Priority.HIGH, true));
            TaskFile.save(file, tasks);
            expectSame("the lines of the file", List.of(TaskFile.HEADER,
                    "1,Revise Java collections,2026-12-10,HIGH,PENDING", "2,Submit lab record,2026-12-11,HIGH,DONE"),
                    Files.readAllLines(file, StandardCharsets.UTF_8));
            expectSame("the tasks load reads back", 2, TaskFile.load(file).tasks().size());
        });

        check("add numbers a new task one more than the highest (TODO 6)", () -> {
            TaskList list = new TaskList(List.of(
                    new Task(1, "Revise Java collections", LocalDate.of(2026, 12, 10), Priority.HIGH, false),
                    new Task(5, "Pay the hostel mess bill", LocalDate.of(2026, 12, 13), Priority.MEDIUM, true)));
            Task task = list.add("  Return library books  ", LocalDate.of(2026, 12, 16), Priority.LOW);
            expectSame("the new task's number", 6, task.getId());
            expectSame("its title, trimmed", "Return library books", task.getTitle());
            expectSame("isDone() of a new task", false, task.isDone());
            expectSame("size() after add", 3, list.size());
        });

        check("add turns down an empty title and a comma, and changes nothing (TODO 6)", () -> {
            TaskList list = new TaskList(List.of());
            for (String title : List.of("", "   ", "Buy pens, paper")) {
                expectThrows("add(" + show(title) + ")", InvalidTaskException.class,
                        () -> list.add(title, LocalDate.of(2026, 12, 16), Priority.LOW));
            }
            expectSame("size() after the turned-down adds", 0, list.size());
        });

        check("complete marks a task as done, and explains a wrong number (TODO 7)", () -> {
            TaskList list = new TaskList(List.of(
                    new Task(1, "Revise Java collections", LocalDate.of(2026, 12, 10), Priority.HIGH, false),
                    new Task(2, "Submit lab record", LocalDate.of(2026, 12, 11), Priority.HIGH, true)));
            list.complete(1);
            expectSame("isDone() of task 1 after complete(1)", true, list.find(1).isDone());
            InvalidTaskException again = expectThrows("complete(2), a task done already", InvalidTaskException.class,
                    () -> list.complete(2));
            expectSame("its message", "Task 2 is done already.", again.getMessage());
            InvalidTaskException missing = expectThrows("complete(99)", InvalidTaskException.class, () -> list.complete(99));
            expectSame("its message", "There is no task 99.", missing.getMessage());
        });

        check("delete takes off the task with that number, not the one in that place (TODO 7)", () -> {
            TaskList list = new TaskList(List.of(
                    new Task(1, "Revise Java collections", LocalDate.of(2026, 12, 10), Priority.HIGH, false),
                    new Task(2, "Submit lab record", LocalDate.of(2026, 12, 11), Priority.HIGH, false),
                    new Task(3, "Read chapter 4 of the DBMS notes", LocalDate.of(2026, 12, 12), Priority.MEDIUM, false)));
            list.delete(2);
            List<Integer> left = new ArrayList<>();
            for (Task task : list.all()) {
                left.add(task.getId());
            }
            expectSame("the numbers left after delete(2)", List.of(1, 3), left);
            expectThrows("delete(7)", InvalidTaskException.class, () -> list.delete(7));
            expectSame("size() after delete(7)", 2, list.size());
        });

        check("The program: broken lines are reported, and changes go to tasks.csv (TODOs 1 to 7)", () -> {
            Path sample = tempPath(".csv");
            Files.copy(Path.of("java_tasks_sample_v1.csv"), sample);
            byte[] before = Files.readAllBytes(sample);
            Path file = tempPath(".csv");
            Screen screen = new Screen();
            TaskBook.run(typing("add", "Collect the hall ticket", "2026-12-24", "high", "done 1", "delete 3", "list",
                    "quit"), screen.out, file, sample);
            String text = screen.text();
            for (String part : List.of("Loaded 12 tasks", "Line 10: not a real date: 2026-13-05", "Added task 13.",
                    "Task 1 is done.", "Deleted task 3: Read chapter 4 of the DBMS notes.", "Goodbye.")) {
                expect(text.contains(part), "the program did not print " + show(part) + ":\n" + text);
            }
            expect(Files.exists(file), "the changes were not saved to tasks.csv");
            TaskFile.Loaded saved = TaskFile.load(file);
            expectSame("the number of tasks saved", 12, saved.tasks().size());
            expectSame("the problems in the saved file", List.of(), saved.problems());
            expect(Arrays.equals(before, Files.readAllBytes(sample)), "the sample file was changed");
        });

        check("The program: wrong commands and numbers are explained, never a crash (TODOs 1 to 7)", () -> {
            Path sample = tempPath(".csv");
            Files.copy(Path.of("java_tasks_sample_v1.csv"), sample);
            Path file = tempPath(".csv");
            Screen screen = new Screen();
            TaskBook.run(typing("done", "done two", "delete 99", "add", "", "2026-12-24", "LOW", "add", "Book a cab",
                    "2026-02-30", "fly", "quit"), screen.out, file, sample);
            String text = screen.text();
            for (String part : List.of("Not done: Type the task's number after the command, such as done 3.",
                    "Not done: There is no task 99.", "Not done: The title cannot be empty.",
                    "Not done: not a real date: 2026-02-30", "Commands: list, add, done N, delete N, quit", "Goodbye.")) {
                expect(text.contains(part), "the program did not print " + show(part) + ":\n" + text);
            }
            expect(!Files.exists(file), "nothing was changed, so tasks.csv should not have been written");
        });

        check("test/TaskManagerTest.java has at least 8 JUnit tests (TODO 8)", () -> {
            Path tests = Path.of("test", "TaskManagerTest.java");
            expect(Files.exists(tests), "there is no test/TaskManagerTest.java in this folder");
            int count = 0;
            for (String line : Files.readAllLines(tests, StandardCharsets.UTF_8)) {
                if (line.trim().startsWith("@Test")) {
                    count++;
                }
            }
            expect(count >= 8, "it has " + count + " tests: write at least " + (8 - count) + " more, each with @Test above it");
        });
    }
}
