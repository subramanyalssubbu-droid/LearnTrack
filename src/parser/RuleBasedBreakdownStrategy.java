package parser;

import java.util.Arrays;
import java.util.List;
import api.TaskRequest;
import model.Task;

public final class RuleBasedBreakdownStrategy implements BreakdownStrategy {
    @Override
    public List<TaskRequest> breakDown(Task task) {
        List<String> parts = Arrays.stream(task.getDescription().split("(?i)\\band\\b|,"))
                .map(String::strip).filter(part -> !part.isEmpty()).toList();
        if (parts.size() < 2) {
            parts = List.of("Plan " + task.getTitle(), "Complete " + task.getTitle());
        }
        return parts.stream()
                .map(part -> new TaskRequest(part, part, "false", null, task.getPriority().name()))
                .toList();
    }
}
