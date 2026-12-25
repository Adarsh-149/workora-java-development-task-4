// TaskBook.java: the program. It loads the tasks, then reads commands until quit:
//
//     list          every task, those still to do first
//     add           a new task: it asks for the title, the due date and the priority
//     done 3        marks task 3 as done
//     delete 3      takes task 3 off the list
//     quit          ends the program
//
// Every change is saved to tasks.csv at once. When there is no tasks.csv yet, the list starts from the sample
// file, java_tasks_sample_v1.csv, which the program never changes. (Done: it only calls your methods.)

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class TaskBook {
    static final Path FILE = Path.of("tasks.csv");
    static final Path SAMPLE = Path.of("java_tasks_sample_v1.csv");
    static final String COMMANDS = "Commands: list, add, done N, delete N, quit";

    public static void main(String[] args) {
        run(new Scanner(System.in), System.out, FILE, SAMPLE);
    }

    static void run(Scanner in, PrintStream out, Path file, Path sample) {
        List<Task> start = start(out, file, sample);
        if (start == null) {
            return;
        }
        TaskList list = new TaskList(start);
        out.println(COMMANDS);
        while (true) {
            out.print("> ");
            if (!in.hasNextLine()) {
                return;
            }
            String[] words = in.nextLine().trim().split("\\s+");
            try {
                switch (words[0].toLowerCase(Locale.ROOT)) {
                    case "list":
                        printList(list, out);
                        break;
                    case "add": {
                        String title = ask(in, out, "Title: ");
                        LocalDate due = TaskFile.date(ask(in, out, "Due date (such as 2026-12-24): "));
                        Priority priority = TaskFile.priority(ask(in, out, "Priority (HIGH, MEDIUM, LOW): "));
                        Task task = list.add(title, due, priority);
                        save(list, file, out, "Added task " + task.getId() + ".");
                        break;
                    }
                    case "done": {
                        Task task = list.complete(number(words));
                        save(list, file, out, "Task " + task.getId() + " is done.");
                        break;
                    }
                    case "delete": {
                        Task task = list.delete(number(words));
                        save(list, file, out, "Deleted task " + task.getId() + ": " + task.getTitle() + ".");
                        break;
                    }
                    case "quit":
                        out.println("Goodbye.");
                        return;
                    case "":
                        break;
                    default:
                        out.println(COMMANDS);
                }
            } catch (InvalidTaskException e) {
                out.println("Not done: " + e.getMessage());
            }
        }
    }

    // The tasks to start with, and a message about where they came from. When there is no tasks.csv yet, they
    // come from the sample; when neither file is there, the list starts empty. null means stop: a tasks.csv
    // that is there but cannot be read must not be replaced by an empty list at the first save.
    static List<Task> start(PrintStream out, Path file, Path sample) {
        Path from = Files.exists(file) ? file : sample;
        TaskFile.Loaded loaded;
        try {
            loaded = TaskFile.load(from);
        } catch (NoSuchFileException e) {
            out.println("There is no " + file.getFileName() + " yet, and no " + sample.getFileName()
                    + ": the list starts empty.");
            return new ArrayList<>();
        } catch (IOException e) {
            out.println("Cannot read " + from.getFileName() + " (" + e.getMessage() + "). Nothing was "
                    + "changed.");
            return null;
        }
        out.println("Loaded " + loaded.tasks().size() + " tasks from " + from.getFileName() + ".");
        if (!loaded.problems().isEmpty()) {
            out.println("Left out " + loaded.problems().size() + " lines that could not be read:");
            for (String problem : loaded.problems()) {
                out.println("  " + problem);
            }
        }
        if (from.equals(sample)) {
            out.println("Changes are saved to " + file.getFileName() + "; " + sample.getFileName()
                    + " stays as it is.");
        } else if (!loaded.problems().isEmpty()) {
            out.println("Fix those lines in " + file.getFileName() + " now: the next save leaves them out.");
        }
        return loaded.tasks();
    }

    // Prints the question and gives back the answer, or "" when there is nothing more to read.
    static String ask(Scanner in, PrintStream out, String question) {
        out.print(question);
        return in.hasNextLine() ? in.nextLine() : "";
    }

    // The task number after done or delete.
    static int number(String[] words) throws InvalidTaskException {
        if (words.length == 2 && words[1].matches("\\d{1,9}")) {
            return Integer.parseInt(words[1]);
        }
        throw new InvalidTaskException("Type the task's number after the command, such as done 3.");
    }

    static void printList(TaskList list, PrintStream out) {
        if (list.size() == 0) {
            out.println("There are no tasks. Type add to add one.");
            return;
        }
        out.println(String.format("%3s  %-6s  %-10s  %-8s  %s", "#", "Status", "Due", "Priority", "Task"));
        int toDo = 0;
        for (Task task : list.all()) {
            out.println(task);
            if (!task.isDone()) {
                toDo++;
            }
        }
        out.println(toDo + " to do, " + (list.size() - toDo) + " done.");
    }

    // Saves the list, then says what was done; or says that the change could not be saved.
    static void save(TaskList list, Path file, PrintStream out, String done) {
        try {
            TaskFile.save(file, list.all());
            out.println(done);
        } catch (IOException e) {
            out.println(done + " But it could not be saved to " + file.getFileName() + ": " + e.getMessage());
        }
    }
}
