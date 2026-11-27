# Task API contract

Each public operation is a Java method. The return value is an `ApiResponse` with an integer `status()` and a JSON-compatible map from `body()`. For console output, `toJson()` wraps them in `{"status": ..., "body": ...}`.

| Method | Successful response | Operation-specific failure statuses |
| --- | --- | --- |
| `createTask(TaskRequest request)` | 201 with `task` | 400 |
| `createTask(TaskRequest request, String key)` | 201 with `task` | 400, 422 |
| `createTaskFromText(String text, String key)` | 201 with `task` | 400, 422, 502, 503 |
| `getTask(int id)` | 200 with `task` | 404 |
| `updateTask(int id, TaskRequest request)` | 200 with `task` | 400, 404 |
| `completeTask(int id)` | 200 with `task` | 404 |
| `deleteTask(int id)` | 200 with `deletedId` | 404 |
| `createSubtask(int parentId, TaskRequest request)` | 201 with `task` | 400, 404 |
| `listSubtasks(int parentId)` | 200 with `items` | 404 |
| `breakDownTask(int id, String key)` | 201 with `items` | 400, 404, 422, 502, 503 |
| `listTasks(TaskQuery query)` | 200 with `items`, `page`, `pageSize`, `totalItems`, `totalPages` | 400 |

Every operation may return 500 for an unexpected exception.

## Request and task fields

- `TaskRequest` takes five strings in this order: `title`, `description`, `completed`, `dueDate`, `priority`. Title and description must be nonblank. The service trims outer whitespace.
- `completed` must be exactly `"true"` or `"false"`. `dueDate` may be null or a real Gregorian calendar date formatted `YYYY-MM-DD` with a year from 0001 to 9999. `priority` may be null for the default `MEDIUM`, or one of `LOW`, `MEDIUM`, `HIGH`.
- A response task contains numeric `id`, string `title` and `description`, Boolean `completed`, date string or null `dueDate`, string `priority`, string or null `recurrence`, and numeric or null `parentId`. Recurrence is stored as descriptive text.
- A full update replaces the request fields and preserves the task ID, parent and recurrence. Completing a completed task returns the task with no second completion event.
- Subtask lists include direct children in ID order and may be empty. Creation and breakdown reject a subtask as a parent. Deletion removes the task and its children in one repository operation.
- Text creation uses the injected strategy and date, saves an incomplete task with medium priority, and validates all model output. Breakdown matches the parent's priority, validates every generated request, and saves the entire batch together.

## Query and retry behavior

A null query is equivalent to `TaskQuery.builder().build()`. A query searches both root tasks and subtasks. Filters are combined with AND. Built-in filters cover completion, priority, search, parent ID and inclusive due-date ceiling. Search is case-insensitive over title and description. The built-in sorts are ID ascending (default), title ascending, due date ascending with undated tasks last, and priority descending. ID breaks ties. Pages start at 1 with a default size of 20. Both values must be positive. An out-of-range page returns an empty `items` list and preserves the counts.

A null idempotency key disables replay. Keys apply across all three keyed operations in this JVM. On a successful replay the original status and body are returned, including after later updates or deletion. Different raw request values or a different operation under the same key produce 422. Failed requests leave the key available. Tasks and keys are kept in memory for the process lifetime.

## Errors

```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Validation failed",
    "details": [{"field": "title", "issue": "must not be empty"}]
  }
}
```

| Status | Code | When it occurs |
| --- | --- | --- |
| 400 | `VALIDATION_ERROR` | Invalid request fields, blank text, invalid pagination, or an attempted nested subtask |
| 404 | `NOT_FOUND` | A referenced task or parent ID does not exist |
| 422 | `IDEMPOTENCY_CONFLICT` | A successful request already used the key with a different fingerprint |
| 500 | `INTERNAL_ERROR` | An unexpected exception reached the API boundary |
| 502 | `BAD_GATEWAY` | Parser or breakdown failed, timed out, or produced invalid output |
| 503 | `SERVICE_UNAVAILABLE` | LLM mode was selected and `LLM_API_KEY` is absent or blank |

The error `code` and `message` are strings. The `details` array contains field issues for 400 and is empty for other statuses. Provider error bodies and secrets are excluded from API responses.
