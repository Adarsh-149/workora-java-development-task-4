// TaskManagerTest.java: JUnit tests for TaskFile and TaskList. JUnit is not part of Java: the guide's
// "Unit tests with JUnit" gives the one file to download and the two commands that build and run these tests.
//
// Each method with @Test above it is one test. JUnit runs each with a new TaskManagerTest object: first the
// @BeforeEach method, then the test. A test passes when it ends, and fails when an assert finds a difference.

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.beans.Transient;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TaskManagerTest {
    @TempDir
    Path folder;                // JUnit makes a new, empty folder for each test, and deletes it afterwards

    TaskList list;

    @BeforeEach
    void makeList() {
        list = new TaskList(List.of(
                new Task(1, "Revise Java collections", LocalDate.of(2026, 12, 10), Priority.HIGH, false),
                new Task(2, "Submit lab record", LocalDate.of(2026, 12, 11), Priority.HIGH, true)));
    }

    @Test
    void parseReadsAGoodLine() throws InvalidTaskException {
        Task task = TaskFile.parse("3,Read chapter 4 of the DBMS notes,2026-12-12,MEDIUM,PENDING");
        assertEquals(3, task.getId());
        assertEquals("Read chapter 4 of the DBMS notes", task.getTitle());
        assertEquals(LocalDate.of(2026, 12, 12), task.getDue());
        assertEquals(Priority.MEDIUM, task.getPriority());
        assertFalse(task.isDone());
    }

    @Test
    void parseTurnsDownALineWithAValueMissing() {
        InvalidTaskException e = assertThrows(InvalidTaskException.class,
                () -> TaskFile.parse("13,Prepare viva notes,2026-12-21,HIGH"));
        assertEquals("expected 5 values, found 4", e.getMessage());
    }

    @Test
    void addGivesTheNextNumber() throws InvalidTaskException {
        Task task = list.add("Return library books", LocalDate.of(2026, 12, 16), Priority.LOW);
        assertEquals(3, task.getId());
        assertFalse(task.isDone());
        assertEquals(3, list.size());
    }

    @Test
    void completeMarksTheTaskDone() throws InvalidTaskException {
        list.complete(1);
        assertTrue(list.find(1).isDone());
    }

    @Test
    void saveThenLoadGivesTheSameTasks() throws Exception {
        Path file = folder.resolve("tasks.csv");
        TaskFile.save(file, list.all());
        TaskFile.Loaded loaded = TaskFile.load(file);
        assertEquals(2, loaded.tasks().size());
        assertTrue(loaded.problems().isEmpty());
        assertEquals("Submit lab record", loaded.tasks().get(1).getTitle());
        assertTrue(loaded.tasks().get(1).isDone());
    }

    @Test
    void parseRejectsInvalidDate() {
        InvalidTaskException e = assertThrows(
            InvalidTaskException.class,
            () -> TaskFile.parse("1,Revise Java collections,2026-13-05,HIGH,PENDING")
        );

        assertEquals("not a real date: 2026-13-05", e.getMessage());
    }

    @Test
    void addRejectsEmptyTitle(){
        InvalidTaskException e = assertThrows(
            InvalidTaskException.class,
            () -> list.add("", LocalDate.of(2026,12,12),Priority.HIGH)
        );

        assertEquals("The title cannot be empty.", e.getMessage());
    }

    @Test 
    void deleteRemovesTaskById() throws InvalidTaskException{
        list.delete(2);
        assertEquals(1, list.size());
        assertTrue(list.find(1) != null);
        assertTrue(list.find(2) == null);
    }

    // TODO 8: write at least three more tests, each a method with @Test above it, like the ones above. Test
    // what can go wrong: a date that is not real (2026-13-05) or an unknown priority in parse, an empty title
    // in add, a number that is not on the list in complete or delete, and delete with the number of a task
    // that is not first on the list.
}
