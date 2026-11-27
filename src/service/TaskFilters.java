package service;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import model.Priority;
import model.Task;

public final class TaskFilters {
    private TaskFilters() {}

    public record ByCompletion(boolean completed) implements TaskFilter {
        @Override public boolean matches(Task task) { return task.isCompleted() == completed; }
    }

    public record ByPriority(Priority priority) implements TaskFilter {
        @Override public boolean matches(Task task) { return task.getPriority() == priority; }
    }

    public record DueBy(LocalDate date) implements TaskFilter {
        @Override public boolean matches(Task task) {
            return task.getDueDate() != null && !task.getDueDate().isAfter(date);
        }
    }

    public record ByParent(int parentId) implements TaskFilter {
        @Override public boolean matches(Task task) { return Objects.equals(task.getParentId(), parentId); }
    }

    public record Search(String keyword) implements TaskFilter {
        public Search { keyword = keyword.strip().toLowerCase(Locale.ROOT); }

        @Override public boolean matches(Task task) {
            return task.getTitle().toLowerCase(Locale.ROOT).contains(keyword)
                    || task.getDescription().toLowerCase(Locale.ROOT).contains(keyword);
        }
    }
}
