package api;

public final class TaskRequest {
    private final String title;
    private final String description;
    private final String completed;
    private final String dueDate;
    private final String priority;

    public TaskRequest(String title, String description, String completed, String dueDate, String priority) {
        this.title = title;
        this.description = description;
        this.completed = completed;
        this.dueDate = dueDate;
        this.priority = priority;
    }

    public String title() { return title; }
    public String description() { return description; }
    public String completed() { return completed; }
    public String dueDate() { return dueDate; }
    public String priority() { return priority; }
}
