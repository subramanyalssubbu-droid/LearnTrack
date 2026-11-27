package service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import api.TaskQuery;
import api.TaskRequest;
import event.TaskEventListener;
import exception.BadGatewayException;
import exception.NotFoundException;
import exception.ServiceUnavailableException;
import exception.ValidationException;
import model.Task;
import parser.BreakdownStrategy;
import parser.ParsedTask;
import parser.TaskParser;
import repository.TaskRepository;

public final class TaskService {
    public record Page(List<Task> items, int page, int pageSize, int totalItems, int totalPages) {}

    private final TaskRepository repository;
    private final TaskParser parser;
    private final BreakdownStrategy breakdown;
    private final Clock clock;
    private final TaskValidator validator = new TaskValidator();
    private final List<TaskEventListener> listeners = new CopyOnWriteArrayList<>();

    public TaskService(TaskRepository repository, TaskParser parser, BreakdownStrategy breakdown, Clock clock) {
        this.repository = Objects.requireNonNull(repository);
        this.parser = Objects.requireNonNull(parser);
        this.breakdown = Objects.requireNonNull(breakdown);
        this.clock = Objects.requireNonNull(clock);
    }

    public void addListener(TaskEventListener listener) { listeners.add(Objects.requireNonNull(listener)); }
    public void removeListener(TaskEventListener listener) { listeners.remove(listener); }

    private void announce(String type, Task task) {
        for (TaskEventListener listener : listeners) {
            try {
                listener.onEvent(type, task);
            } catch (RuntimeException error) {
                System.err.println("A task listener failed for event " + type + " on task " + task.getId());
            }
        }
    }

    public Task createTask(TaskRequest request) {
        return saveCreated(validator.build(request, 0, null, null));
    }

    public Task createTaskFromText(String text) {
        if (text == null || text.isBlank()) throw new ValidationException("text", "must not be empty");
        Task task;
        try {
            ParsedTask parsed = parser.parse(text, LocalDate.now(clock).toString());
            TaskRequest request = new TaskRequest(parsed.title(), parsed.description(), "false", parsed.dueDate(), null);
            task = validator.build(request, 0, null, parsed.recurrence());
        } catch (ServiceUnavailableException error) {
            throw error;
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new BadGatewayException("Task parsing was interrupted");
        } catch (Exception error) {
            throw new BadGatewayException("Task parser failed or returned invalid output");
        }
        return saveCreated(task);
    }

    public Task getTask(int id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Task " + id + " was not found"));
    }

    public Task updateTask(int id, TaskRequest request) {
        synchronized (repository) {
            Task previous = getTask(id);
            Task saved = repository.save(validator.build(request, id, previous.getParentId(), previous.getRecurrence()));
            announce("updated", saved);
            if (!previous.isCompleted() && saved.isCompleted()) announce("completed", saved);
            return saved;
        }
    }

    public Task completeTask(int id) {
        synchronized (repository) {
            Task previous = getTask(id);
            if (previous.isCompleted()) return previous;
            Task saved = repository.save(previous.toBuilder().completed(true).build());
            announce("completed", saved);
            return saved;
        }
    }

    public void deleteTask(int id) {
        synchronized (repository) {
            Task task = getTask(id);
            List<Task> children = children(id);
            repository.delete(id);
            children.forEach(child -> announce("deleted", child));
            announce("deleted", task);
        }
    }

    public Task createSubtask(int parentId, TaskRequest request) {
        synchronized (repository) {
            requireParent(parentId);
            return saveCreated(validator.build(request, 0, parentId, null));
        }
    }

    public List<Task> listSubtasks(int parentId) {
        synchronized (repository) {
            getTask(parentId);
            return children(parentId);
        }
    }

    public List<Task> breakDownTask(int id) {
        Task parent = requireParent(id);
        List<Task> drafts = new ArrayList<>();
        try {
            List<TaskRequest> requests = breakdown.breakDown(parent);
            if (requests.isEmpty()) throw new IllegalArgumentException("No subtasks were returned");
            for (TaskRequest request : requests) drafts.add(validator.build(request, 0, id, null));
        } catch (ServiceUnavailableException error) {
            throw error;
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new BadGatewayException("Task breakdown was interrupted");
        } catch (Exception error) {
            throw new BadGatewayException("Breakdown failed or returned invalid subtasks");
        }
        synchronized (repository) {
            requireParent(id);
            List<Task> saved = repository.saveAll(drafts);
            saved.forEach(task -> announce("created", task));
            return saved;
        }
    }

    public Page listTasks(TaskQuery query) {
        TaskQuery criteria = query == null ? TaskQuery.builder().build() : query;
        if (criteria.page() < 1) throw new ValidationException("page", "must be at least 1");
        if (criteria.pageSize() < 1) throw new ValidationException("pageSize", "must be at least 1");
        List<Task> matches = repository.findAll().stream()
                .filter(task -> criteria.filters().stream().allMatch(filter -> filter.matches(task)))
                .sorted(criteria.sort().thenComparingInt(Task::getId)).toList();
        int total = matches.size();
        long offset = ((long) criteria.page() - 1) * criteria.pageSize();
        int start = (int) Math.min(offset, total);
        int end = (int) Math.min(offset + criteria.pageSize(), total);
        int pages = (int) ((total + (long) criteria.pageSize() - 1) / criteria.pageSize());
        return new Page(matches.subList(start, end), criteria.page(), criteria.pageSize(), total, pages);
    }

    private Task saveCreated(Task draft) {
        Task saved = repository.save(draft);
        announce("created", saved);
        return saved;
    }

    private Task requireParent(int id) {
        Task task = getTask(id);
        if (task.getParentId() != null) throw new ValidationException("parentId", "a subtask cannot have subtasks");
        return task;
    }

    private List<Task> children(int parentId) {
        TaskFilter filter = new TaskFilters.ByParent(parentId);
        return repository.findAll().stream().filter(filter::matches).toList();
    }
}
