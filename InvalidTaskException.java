// InvalidTaskException.java: the program's own exception, for a task that cannot be: an empty title, a date
// that is not a real date, a number that is not on the list, a line of the file that cannot be read.
//
// It extends Exception, which makes it a checked exception: a method that can throw it must say so, with
// "throws InvalidTaskException" after its parameters, and javac makes every caller catch it or say the same.
// No caller can forget it. (A RuntimeException, such as IllegalArgumentException, needs neither.)

public class InvalidTaskException extends Exception {
    public InvalidTaskException(String message) {
        super(message);
    }
}
