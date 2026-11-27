package service;

import java.util.Comparator;
import model.Task;

public final class TaskSorts {
    private TaskSorts() {}

    public static final class ById implements SortStrategy {
        @Override public int compare(Task left, Task right) { return Integer.compare(left.getId(), right.getId()); }
    }

    public static final class ByTitle implements SortStrategy {
        @Override public int compare(Task left, Task right) {
            return String.CASE_INSENSITIVE_ORDER.compare(left.getTitle(), right.getTitle());
        }
    }

    public static final class ByDueDate implements SortStrategy {
        private static final Comparator<Task> ORDER =
                Comparator.comparing(Task::getDueDate, Comparator.nullsLast(Comparator.naturalOrder()));

        @Override public int compare(Task left, Task right) { return ORDER.compare(left, right); }
    }

    public static final class ByPriority implements SortStrategy {
        @Override public int compare(Task left, Task right) {
            return right.getPriority().compareTo(left.getPriority());
        }
    }
}
