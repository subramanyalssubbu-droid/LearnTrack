package exception;

import java.util.List;

public final class ValidationException extends ApiException {
    private static final long serialVersionUID = 1L;
    public record FieldIssue(String field, String issue) {}
    private final List<FieldIssue> details;

    public ValidationException(List<FieldIssue> details) {
        super(400, "VALIDATION_ERROR", "Validation failed");
        this.details = List.copyOf(details);
    }

    public ValidationException(String field, String issue) {
        this(List.of(new FieldIssue(field, issue)));
    }

    public List<FieldIssue> details() { return details; }
}
