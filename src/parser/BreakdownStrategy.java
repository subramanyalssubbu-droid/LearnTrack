package parser;

import java.util.List;
import api.TaskRequest;
import model.Task;

@FunctionalInterface
public interface BreakdownStrategy {
    List<TaskRequest> breakDown(Task task) throws Exception;
}
