package api;

import java.util.LinkedHashMap;
import java.util.Map;
import parser.SimpleJson;

public record ApiResponse(int status, Map<String, Object> body) {
    public ApiResponse {
        body = Map.copyOf(body);
    }

    public String toJson() {
        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("status", status);
        envelope.put("body", body);
        return SimpleJson.stringify(envelope);
    }

    @Override public String toString() { return toJson(); }
}
