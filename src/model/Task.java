package model;

import java.time.LocalDate;
import java.util.Objects;

public final class Task {
    private final int id;
    private final String title;
    private final String description;
    private final boolean completed;
    private final LocalDate dueDate;
    private final Priority priority;
    private final String recurrence;
    private final Integer parentId;

    private Task(Builder builder) {
        id = builder.id;
        title = requireText(builder.title);
        description = requireText(builder.description);
        completed = Objects.requireNonNull(builder.completed, "completed is required");
        dueDate = builder.dueDate;
        priority = Objects.requireNonNull(builder.priority, "priority is required");
        recurrence = builder.recurrence;
        parentId = builder.parentId;
    }

    private static String requireText(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Task text is required");
        return value;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public boolean isCompleted() { return completed; }
    public LocalDate getDueDate() { return dueDate; }
    public Priority getPriority() { return priority; }
    public String getRecurrence() { return recurrence; }
    public Integer getParentId() { return parentId; }

    public static Builder builder() { return new Builder(); }

    public Builder toBuilder() {
        return builder().id(id).title(title).description(description).completed(completed)
                .dueDate(dueDate).priority(priority).recurrence(recurrence).parentId(parentId);
    }

    public static final class Builder {
        private int id;
        private String title;
        private String description;
        private Boolean completed;
        private LocalDate dueDate;
        private Priority priority = Priority.MEDIUM;
        private String recurrence;
        private Integer parentId;

        private Builder() {}

        public Builder id(int value) { id = value; return this; }
        public Builder title(String value) { title = value; return this; }
        public Builder description(String value) { description = value; return this; }
        public Builder completed(boolean value) { completed = value; return this; }
        public Builder dueDate(LocalDate value) { dueDate = value; return this; }
        public Builder priority(Priority value) { priority = value; return this; }
        public Builder recurrence(String value) { recurrence = value; return this; }
        public Builder parentId(Integer value) { parentId = value; return this; }
        public Task build() { return new Task(this); }
    }
}
