package app;

import java.time.Clock;
import api.ApiResponse;
import api.TaskApi;
import api.TaskQuery;
import api.TaskRequest;
import event.AuditTrailListener;
import event.ConsoleLogListener;
import model.Priority;
import parser.ParserFactory;
import repository.InMemoryTaskRepository;
import service.TaskService;
import service.TaskSorts;

public final class Main {
    private Main() {}

    public static void main(String[] args) {
        System.out.println("Task Manager started");
        boolean live = args.length > 0 && "--llm".equals(args[0]);
        var strategies = live ? ParserFactory.fromEnvironment() : ParserFactory.offline();
        var repository = InMemoryTaskRepository.getInstance();
        var service = new TaskService(repository, strategies.taskParser(), strategies.breakdownStrategy(), Clock.systemDefaultZone());
        var api = new TaskApi(service);
        var audit = new AuditTrailListener();
        var console = new ConsoleLogListener();
        service.addListener(audit);
        service.addListener(console);

        var request = new TaskRequest("Plan demo", "Write slides and rehearse", "false", "2026-12-02", "HIGH");
        show("createTask", api.createTask(request, "demo-create"));
        show("createTask retry", api.createTask(request, "demo-create"));
        System.out.println("Repository size after retry = " + repository.findAll().size());
        show("getTask", api.getTask(1));
        show("updateTask", api.updateTask(1, new TaskRequest("Plan demo", "Write slides and rehearse", "false", "2026-12-03", "HIGH")));
        show("completeTask", api.completeTask(1));
        show("createSubtask", api.createSubtask(1, new TaskRequest("Book room", "Book a room", "false", null, "HIGH")));
        show("breakDownTask", api.breakDownTask(1, "demo-breakdown"));
        show("listSubtasks", api.listSubtasks(1));

        int creationEvents = audit.count("created");
        service.removeListener(audit);
        show("createTaskFromText", api.createTaskFromText("Remind me to pay rent on the 1st of every month", "demo-text"));
        System.out.printf("Removed audit listener creation count before = %d, after = %d%n",
                creationEvents, audit.count("created"));
        show("listTasks", api.listTasks(TaskQuery.builder().completed(false).priority(Priority.HIGH)
                .search("room").sort(new TaskSorts.ByTitle()).page(1).pageSize(1).build()));
        show("createTask validation", api.createTask(new TaskRequest("", "Example", "false", null, null)));
        show("Repository before deletion", api.listTasks(null));
        show("deleteTask", api.deleteTask(1));
        show("Repository after deletion", api.listTasks(null));
    }

    private static void show(String operation, ApiResponse response) {
        System.out.println(operation + " -> " + response.toJson());
    }
}
