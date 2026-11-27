package service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import api.TaskRequest;
import exception.ValidationException;
import exception.ValidationException.FieldIssue;
import model.Priority;
import model.Task;

final class TaskValidator {
    Task build(TaskRequest request, int id, Integer parentId, String recurrence) {
        if (request == null) throw new ValidationException("request", "is required");
        List<FieldIssue> issues = new ArrayList<>();
        required(issues, "title", request.title());
        required(issues, "description", request.description());
        if (!"true".equals(request.completed()) && !"false".equals(request.completed())) {
            issues.add(new FieldIssue("completed", "must be exactly true or false"));
        }

        LocalDate date = null;
        if (request.dueDate() != null) {
            try {
                if (!request.dueDate().matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
                    throw new IllegalArgumentException("Invalid date format");
                }
                date = LocalDate.parse(request.dueDate());
                if (date.getYear() == 0) throw new IllegalArgumentException("Invalid year");
            } catch (DateTimeParseException | IllegalArgumentException error) {
                issues.add(new FieldIssue("dueDate", "must be a real YYYY-MM-DD date"));
            }
        }

        Priority priority = Priority.MEDIUM;
        if (request.priority() != null) {
            try {
                priority = Priority.valueOf(request.priority());
            } catch (IllegalArgumentException error) {
                issues.add(new FieldIssue("priority", "must be LOW, MEDIUM, or HIGH"));
            }
        }
        if (recurrence != null) required(issues, "recurrence", recurrence);
        if (!issues.isEmpty()) throw new ValidationException(issues);

        return Task.builder().id(id).parentId(parentId).title(request.title().strip())
                .description(request.description().strip()).completed(Boolean.parseBoolean(request.completed()))
                .dueDate(date).priority(priority).recurrence(recurrence == null ? null : recurrence.strip()).build();
    }

    private void required(List<FieldIssue> issues, String field, String value) {
        if (value == null || value.isBlank()) issues.add(new FieldIssue(field, "must not be empty"));
    }
}
