package app;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import api.ApiResponse;
import api.TaskApi;
import api.TaskQuery;
import api.TaskRequest;
import event.AuditTrailListener;
import model.Priority;
import parser.ParserFactory;
import repository.InMemoryTaskRepository;
import service.TaskService;
import service.TaskSorts;

public final class TestRunner {
    private static final InMemoryTaskRepository REPOSITORY = InMemoryTaskRepository.getInstance();
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-27T12:00:00Z"), ZoneOffset.UTC);
    private static final String VALID_JSON = """
            {"title":"Pay rent","description":"Pay the monthly rent","dueDate":"2026-12-01",
             "recurrence":"Monthly on day 1"}
            """;
    private static int passed;
    private static int failed;

    private TestRunner() {}

    public static void main(String[] args) {
        run("CRUD, completion and unknown IDs", TestRunner::crud);
        run("Validation, leap years and aggregated details", TestRunner::validation);
        run("Direct replay and conflicts including different operations", TestRunner::directRetry);
        run("Delimiters and null values are distinct in fingerprints", TestRunner::fingerprints);
        run("Validation failure leaves the key available", TestRunner::retryAfterFailure);
        run("LLM parsing uses today's date and replay skips the client", TestRunner::parse);
        run("Bad model fields, malformed output and timeouts save nothing", TestRunner::badParse);
        run("Offline parser handles tomorrow and monthly on the first", TestRunner::offlineDates);
        run("Subtask nesting, unknown parents and cascading deletion", TestRunner::subtasks);
        run("Breakdown replay creates one set of subtasks", TestRunner::breakdown);
        run("Breakdown is all-or-nothing and failure permits retry", TestRunner::badBreakdown);
        run("Combined filtering, search, sorting and pagination", TestRunner::queries);
        run("Observers receive events until removed", TestRunner::observers);
        run("Concurrent retries call the parser once", TestRunner::concurrentRetry);
        if (System.getenv("LLM_API_KEY") == null || System.getenv("LLM_API_KEY").isBlank()) {
            run("Missing key in explicit LLM mode produces 503", TestRunner::missingKey);
        }
        System.out.printf("%d passed, %d failed%n", passed, failed);
        if (failed > 0) System.exit(1);
    }

    private static void crud() {
        TaskApi api = offline();
        int id = id(api.createTask(request("First")));
        equal("First", task(api.getTask(id)).get("title"));
        equal("Updated", task(api.updateTask(id, request("Updated"))).get("title"));
        equal(true, task(api.completeTask(id)).get("completed"));
        equal(200, api.deleteTask(id).status());
        error(api.getTask(id), 404, "NOT_FOUND");
        error(api.updateTask(id, request("Missing")), 404, "NOT_FOUND");
        error(api.completeTask(id), 404, "NOT_FOUND");
        error(api.deleteTask(id), 404, "NOT_FOUND");
    }

    private static void validation() {
        TaskApi api = offline();
        var reply = error(api.createTask(new TaskRequest(" ", null, "TRUE", "2026-02-30", "URGENT")),
                400, "VALIDATION_ERROR");
        equal(5, ((List<?>) reply.get("details")).size());
        error(api.createTask(null), 400, "VALIDATION_ERROR");
        error(api.createTask(new TaskRequest("Leap", "Real date", "false", "2026-02-29", null)),
                400, "VALIDATION_ERROR");
        equal(201, api.createTask(new TaskRequest("Leap", "Real date", "false", "2028-02-29", null)).status());
        error(api.createTaskFromText("  ", null), 400, "VALIDATION_ERROR");
    }

    private static void directRetry() {
        TaskApi api = offline();
        var original = api.createTask(request("First"), "direct");
        equal(201, original.status());
        equal(original, api.createTask(request("First"), "direct"));
        error(api.createTask(request("Different"), "direct"), 422, "IDEMPOTENCY_CONFLICT");
        error(api.createTaskFromText("New task", "direct"), 422, "IDEMPOTENCY_CONFLICT");
        equal(1, REPOSITORY.findAll().size());
    }

    private static void fingerprints() {
        TaskApi api = offline();
        equal(201, api.createTask(new TaskRequest("a|b", "c", "false", null, null), "delimiter").status());
        error(api.createTask(new TaskRequest("a", "b|c", "false", null, null), "delimiter"), 422, "IDEMPOTENCY_CONFLICT");
        error(api.createTask(new TaskRequest("a|b", "c", "false", null, "null"), "delimiter"), 422, "IDEMPOTENCY_CONFLICT");
    }

    private static void retryAfterFailure() {
        TaskApi api = offline();
        error(api.createTask(request(""), "retry"), 400, "VALIDATION_ERROR");
        equal(201, api.createTask(request("Fixed"), "retry").status());
        equal(1, REPOSITORY.findAll().size());
    }

    private static void parse() {
        var fake = new FakeLlmClient(VALID_JSON);
        TaskApi api = withFake(fake);
        var first = api.createTaskFromText("Pay rent", "parse");
        equal(201, first.status());
        equal("2026-12-01", task(first).get("dueDate"));
        equal("Monthly on day 1", task(first).get("recurrence"));
        equal(first, api.createTaskFromText("Pay rent", "parse"));
        equal(1, fake.calls());
        equal(1, REPOSITORY.findAll().size());
        equal(true, fake.instructions().contains("2026-11-27"));
    }

    private static void badParse() {
        String[] replies = {VALID_JSON.replace("Pay rent", ""), VALID_JSON.replace("2026-12-01", "2026-02-30"),
                VALID_JSON.replace("\"2026-12-01\"", "123"), VALID_JSON.replace("\"Monthly on day 1\"", "true"),
                "invalid JSON", "{} trailing", null};
        for (String reply : replies) {
            var api = withFake(new FaultyLlmClient(reply));
            error(api.createTaskFromText("Pay rent", "bad-parse"), 502, "BAD_GATEWAY");
            equal(0, REPOSITORY.findAll().size());
        }
        equal(201, withFake(new FakeLlmClient(VALID_JSON)).createTaskFromText("Pay rent", "bad-parse").status());
    }

    private static void offlineDates() {
        TaskApi api = offline();
        equal("2026-11-28", task(api.createTaskFromText("File notes tomorrow", null)).get("dueDate"));
        var monthly = task(api.createTaskFromText("Remind me to pay rent on the 1st of every month", null));
        equal("2026-12-01", monthly.get("dueDate"));
        equal("Every month on day 1", monthly.get("recurrence"));
    }

    private static void subtasks() {
        TaskApi api = offline();
        int parent = id(api.createTask(request("Parent")));
        var created = api.createSubtask(parent, request("Child"));
        int child = id(created);
        equal(parent, task(created).get("parentId"));
        equal(1, items(api.listSubtasks(parent)).size());
        error(api.createSubtask(child, request("Nested")), 400, "VALIDATION_ERROR");
        error(api.breakDownTask(child, null), 400, "VALIDATION_ERROR");
        error(api.listSubtasks(-1), 404, "NOT_FOUND");
        error(api.createSubtask(-1, request("Missing")), 404, "NOT_FOUND");
        error(api.breakDownTask(-1, null), 404, "NOT_FOUND");
        equal(200, api.deleteTask(parent).status());
        error(api.getTask(child), 404, "NOT_FOUND");
        equal(0, REPOSITORY.findAll().size());
    }

    private static void breakdown() {
        var fake = new FakeLlmClient("Draft|Write a draft\nReview|Review the draft");
        TaskApi api = withFake(fake);
        int parent = id(api.createTask(request("Prepare")));
        var response = api.breakDownTask(parent, "breakdown");
        equal(201, response.status());
        equal(2, items(response).size());
        equal(response, api.breakDownTask(parent, "breakdown"));
        equal(1, fake.calls());
        equal(3, REPOSITORY.findAll().size());
        error(api.breakDownTask(-1, "breakdown"), 422, "IDEMPOTENCY_CONFLICT");
    }

    private static void badBreakdown() {
        var api = withFake(new FaultyLlmClient("Draft|Write it\nReview|  "));
        int parent = id(api.createTask(request("Prepare")));
        error(api.breakDownTask(parent, "repair"), 502, "BAD_GATEWAY");
        equal(0, items(api.listSubtasks(parent)).size());
        for (String reply : new String[]{"no pipes\nstill no pipes", null}) {
            error(withFake(new FaultyLlmClient(reply)).breakDownTask(parent, "repair"), 502, "BAD_GATEWAY");
            equal(1, REPOSITORY.findAll().size());
        }
        var repaired = withFake(new FakeLlmClient("Draft|Write it\nReview|Read it"));
        equal(201, repaired.breakDownTask(parent, "repair").status());
        equal(2, items(api.listSubtasks(parent)).size());
    }

    private static void queries() {
        TaskApi api = offline();
        api.createTask(new TaskRequest("Z project", "Prepare report", "false", null, "HIGH"));
        api.createTask(new TaskRequest("A project", "Prepare report", "false", "2026-12-02", "HIGH"));
        api.createTask(new TaskRequest("Closed project", "Prepare report", "true", null, "HIGH"));
        api.createTask(new TaskRequest("Low project", "Prepare report", "false", null, "LOW"));
        api.createTask(new TaskRequest("Other task", "Buy milk", "false", null, "HIGH"));
        var builder = TaskQuery.builder().completed(false).priority(Priority.HIGH).search("REPORT")
                .sort(new TaskSorts.ByTitle()).pageSize(1);
        var first = api.listTasks(builder.build());
        equal(2, first.body().get("totalItems"));
        equal(2, first.body().get("totalPages"));
        equal("A project", ((Map<?, ?>) items(first).get(0)).get("title"));
        equal("Z project", ((Map<?, ?>) items(api.listTasks(builder.page(2).build())).get(0)).get("title"));
        equal(0, items(api.listTasks(builder.page(Integer.MAX_VALUE).build())).size());
        error(api.listTasks(builder.page(0).build()), 400, "VALIDATION_ERROR");
        error(api.listTasks(builder.page(1).pageSize(0).build()), 400, "VALIDATION_ERROR");
    }

    private static void observers() {
        var service = service(ParserFactory.offline());
        var audit = new AuditTrailListener();
        service.addListener(audit);
        var api = new TaskApi(service);
        int id = id(api.createTask(request("Created")));
        api.updateTask(id, new TaskRequest("Updated", "Description", "true", null, null));
        api.completeTask(id);
        api.deleteTask(id);
        service.removeListener(audit);
        api.createTask(request("After removal"));
        for (String event : List.of("created", "updated", "completed", "deleted")) equal(1, audit.count(event));
    }

    private static void concurrentRetry() throws Exception {
        var fake = new FakeLlmClient(VALID_JSON);
        TaskApi api = withFake(fake);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var first = pool.submit(() -> api.createTaskFromText("Pay rent", "parallel"));
            var second = pool.submit(() -> api.createTaskFromText("Pay rent", "parallel"));
            var response = first.get(3, TimeUnit.SECONDS);
            equal(201, response.status());
            equal(response, second.get(3, TimeUnit.SECONDS));
            equal(1, fake.calls());
            equal(1, REPOSITORY.findAll().size());
        } finally {
            pool.shutdownNow();
        }
    }

    private static void missingKey() {
        var api = new TaskApi(service(ParserFactory.fromEnvironment()));
        error(api.createTaskFromText("Make dinner", null), 503, "SERVICE_UNAVAILABLE");
        equal(0, REPOSITORY.findAll().size());
        int id = id(api.createTask(request("Dinner")));
        error(api.breakDownTask(id, null), 503, "SERVICE_UNAVAILABLE");
        equal(1, REPOSITORY.findAll().size());
    }

    private static TaskApi offline() { return new TaskApi(service(ParserFactory.offline())); }

    private static TaskApi withFake(parser.LlmClient client) {
        return new TaskApi(service(ParserFactory.withClient(client)));
    }

    private static TaskService service(ParserFactory.Strategies strategies) {
        return new TaskService(REPOSITORY, strategies.taskParser(), strategies.breakdownStrategy(), CLOCK);
    }

    private static TaskRequest request(String title) {
        return new TaskRequest(title, "Description", "false", null, null);
    }

    private static int id(ApiResponse response) {
        equal(201, response.status());
        return (Integer) task(response).get("id");
    }

    private static Map<?, ?> task(ApiResponse response) { return (Map<?, ?>) response.body().get("task"); }

    private static List<?> items(ApiResponse response) { return (List<?>) response.body().get("items"); }

    private static Map<?, ?> error(ApiResponse response, int status, String code) {
        equal(status, response.status());
        equal(Set.of("error"), response.body().keySet());
        Map<?, ?> error = (Map<?, ?>) response.body().get("error");
        equal(Set.of("code", "message", "details"), error.keySet());
        equal(code, error.get("code"));
        equal(true, error.get("message") instanceof String);
        equal(true, error.get("details") instanceof List<?>);
        return error;
    }

    private static void equal(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) throw new AssertionError("Expected " + expected + ", got " + actual);
    }

    private static void run(String name, CheckedTest test) {
        REPOSITORY.findAll().forEach(task -> REPOSITORY.delete(task.getId()));
        try {
            test.run();
            passed++;
            System.out.println("PASS " + name);
        } catch (Exception | AssertionError error) {
            failed++;
            System.out.println("FAIL " + name + " -> " + error);
        }
    }

    @FunctionalInterface
    private interface CheckedTest { void run() throws Exception; }
}
