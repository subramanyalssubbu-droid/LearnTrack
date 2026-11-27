package api;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import exception.ConflictException;

public final class IdempotencyStore {
    private record Entry(String fingerprint, ApiResponse response) {}

    private static final IdempotencyStore INSTANCE = new IdempotencyStore();
    private final Map<String, Entry> entries = new HashMap<>();

    private IdempotencyStore() {}

    public static IdempotencyStore getInstance() { return INSTANCE; }

    public ApiResponse execute(String key, String fingerprint, Supplier<ApiResponse> action) {
        if (key == null) return action.get();
        synchronized (entries) {
            Entry previous = entries.get(key);
            if (previous != null) {
                if (!previous.fingerprint().equals(fingerprint)) {
                    throw new ConflictException("Idempotency key already used with a different request");
                }
                return previous.response();
            }
            ApiResponse response = action.get();
            if (response.status() >= 200 && response.status() < 300) {
                entries.put(key, new Entry(fingerprint, response));
            }
            return response;
        }
    }
}
