// Priority.java: how urgent a task is. (Done: you do not need to change it.)
//
// An enum is a type with a fixed list of values: a Priority can only be HIGH, MEDIUM or LOW, never "URGENT"
// or a spelling mistake. Priority.valueOf("HIGH") gives HIGH, and throws IllegalArgumentException for a word
// that is not on the list. Enum values are ordered as written, so HIGH comes before MEDIUM in a sort.

public enum Priority {
    HIGH, MEDIUM, LOW
}
