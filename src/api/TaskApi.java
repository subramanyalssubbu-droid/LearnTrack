package api;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import exception.ApiException;
import model.Task;
import parser.SimpleJson;
import service.TaskService;

public final class TaskApi {
    private final TaskService service;
    private final IdempotencyStore idempotency = IdempotencyStore.getInstance();

    public TaskApi(TaskService service) { this.service = Objects.requireNonNull(service); }

    public ApiResponse createTask(TaskRequest request) { return createTask(request, null); }

    public ApiResponse createTask(TaskRequest request, String key) {
        return respond(() -> idempotency.execute(key, fingerprint("create", request),
                () -> task(201, service.createTask(request))));
    }

    public ApiResponse createTaskFromText(String text, String key) {
        return respond(() -> idempotency.execute(key, fingerprint("parse", text),
                () -> task(201, service.createTaskFromText(text))));
    }

    public ApiResponse getTask(int id) {
        return respond(() -> task(200, service.getTask(id)));
    }

    public ApiResponse updateTask(int id, TaskRequest request) {
        return respond(() -> task(200, service.updateTask(id, request)));
    }

    public ApiResponse completeTask(int id) {
        return respond(() -> task(200, service.completeTask(id)));
    }

    public ApiResponse deleteTask(int id) {
        return respond(() -> {
            service.deleteTask(id);
            return new ApiResponse(200, Map.of("deletedId", id));
        });
    }

    public ApiResponse createSubtask(int parentId, TaskRequest request) {
        return respond(() -> task(201, service.createSubtask(parentId, request)));
    }

    public ApiResponse listSubtasks(int parentId) {
        return respond(() -> tasks(200, service.listSubtasks(parentId)));
    }

    public ApiResponse breakDownTask(int id, String key) {
        return respond(() -> idempotency.execute(key, fingerprint("breakdown", id),
                () -> tasks(201, service.breakDownTask(id))));
    }

    public ApiResponse listTasks(TaskQuery query) {
        return respond(() -> {
            TaskService.Page page = service.listTasks(query);
            return new ApiResponse(200, Map.of("items", views(page.items()), "page", page.page(),
                    "pageSize", page.pageSize(), "totalItems", page.totalItems(), "totalPages", page.totalPages()));
        });
    }

    private static ApiResponse respond(Supplier<ApiResponse> operation) {
        try {
            return operation.get();
        } catch (ApiException error) {
            return ErrorResponseFactory.from(error);
        } catch (Exception error) {
            return ErrorResponseFactory.unexpected();
        }
    }

    private static String fingerprint(String operation, Object input) {
        if (input instanceof TaskRequest request) {
            return SimpleJson.stringify(Arrays.asList(operation, request.title(), request.description(),
                    request.completed(), request.dueDate(), request.priority()));
        }
        return SimpleJson.stringify(Arrays.asList(operation, input));
    }

    private static ApiResponse task(int status, Task task) {
        return new ApiResponse(status, Map.of("task", view(task)));
    }

    private static ApiResponse tasks(int status, List<Task> tasks) {
        return new ApiResponse(status, Map.of("items", views(tasks)));
    }

    private static List<Map<String, Object>> views(List<Task> tasks) {
        return tasks.stream().map(TaskApi::view).toList();
    }

    private static Map<String, Object> view(Task task) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("id", task.getId());
        fields.put("title", task.getTitle());
        fields.put("description", task.getDescription());
        fields.put("completed", task.isCompleted());
        fields.put("dueDate", task.getDueDate() == null ? null : task.getDueDate().toString());
        fields.put("priority", task.getPriority().name());
        fields.put("recurrence", task.getRecurrence());
        fields.put("parentId", task.getParentId());
        return Collections.unmodifiableMap(fields);
    }
}
