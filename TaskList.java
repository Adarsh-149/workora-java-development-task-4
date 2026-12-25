// TaskList.java: the tasks, and what can be done to them. A method that cannot do what it is asked throws
// InvalidTaskException with a message for the person, and changes nothing.

import java.security.InvalidKeyException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class TaskList {
    private final List<Task> tasks = new ArrayList<>();

    public TaskList(List<Task> start) {
        tasks.addAll(start);
    }

    public int size() {
        return tasks.size();
    }

    // Every task: those still to do first, by due date, then by priority; then the done ones. (Done.)
    public List<Task> all() {
        List<Task> sorted = new ArrayList<>(tasks);
        sorted.sort(Comparator.comparing(Task::isDone).thenComparing(Task::getDue)
                .thenComparing(Task::getPriority));
        return sorted;
    }

    // The task with this number, or null when there is none. (Done.)
    public Task find(int id) {
        for (Task task : tasks) {
            if (task.getId() == id) {
                return task;
            }
        }
        return null;
    }

    // One more than the highest number on the list, or 1 when the list is empty. (Done.)
    int nextId() {
        int highest = 0;
        for (Task task : tasks) {
            highest = Math.max(highest, task.getId());
        }
        return highest + 1;
    }

    // A new task, not done yet, with the next number. Gives back the task.
    public Task add(String title, LocalDate due, Priority priority) throws InvalidTaskException {
        title = title.trim();

        if(title.isEmpty()){
            throw new InvalidTaskException("The title cannot be empty.");
        }
        if(title.contains(",")){
            throw new InvalidTaskException("The title cannot contain a comma.");
        }

        Task task = new Task(nextId(), title, due, priority, false);

        tasks.add(task);
        
        return task;
    }

    // Marks task id as done, and gives it back.
    public Task complete(int id) throws InvalidTaskException {
        Task matchedTask = find(id);
        
        if(matchedTask == null){
            throw new InvalidTaskException("There is no task " + id + ".");
        }
        if(matchedTask.isDone()){
            throw new InvalidTaskException("Task " + id + " is done already.");
        }
        
        matchedTask.markDone();

        return matchedTask;
    }

    // Takes task id off the list, and gives it back.
    public Task delete(int id) throws InvalidTaskException {
        Task task = find(id);

        if (task == null){
            throw new InvalidTaskException("There is no task " + id + ".");
        }

        tasks.remove(task);

        return task;
    }
}
