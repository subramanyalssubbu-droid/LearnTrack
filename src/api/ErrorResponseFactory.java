package api;

import java.util.List;
import java.util.Map;
import exception.ApiException;
import exception.ValidationException;

public final class ErrorResponseFactory {
    private ErrorResponseFactory() {}

    public static ApiResponse from(ApiException error) {
        List<Map<String, String>> details = error instanceof ValidationException validation
                ? validation.details().stream()
                    .map(issue -> Map.of("field", issue.field(), "issue", issue.issue())).toList()
                : List.of();
        return response(error.status(), error.code(), error.getMessage(), details);
    }

    public static ApiResponse unexpected() {
        return response(500, "INTERNAL_ERROR", "An unexpected error occurred", List.of());
    }

    private static ApiResponse response(int status, String code, String message, List<Map<String, String>> details) {
        return new ApiResponse(status, Map.of("error", Map.of("code", code, "message", message, "details", details)));
    }
}
