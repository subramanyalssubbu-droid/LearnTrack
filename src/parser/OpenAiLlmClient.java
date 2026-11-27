package parser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public final class OpenAiLlmClient implements LlmClient {
    private final String key;
    private final String model;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();

    public OpenAiLlmClient(String key, String model) {
        this.key = key;
        this.model = model;
    }

    @Override
    public String complete(String instructions, String input) throws IOException, InterruptedException {
        String payload = SimpleJson.stringify(Map.of("model", model, "messages", List.of(
                Map.of("role", "system", "content", instructions),
                Map.of("role", "user", "content", input))));
        var request = HttpRequest.newBuilder(URI.create("https://api.openai.com/v1/chat/completions"))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + key)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IOException("Model provider rejected the request");
        var envelope = SimpleJson.object(response.body());
        if (envelope.get("choices") instanceof List<?> choices && !choices.isEmpty()
                && choices.get(0) instanceof Map<?, ?> choice
                && "stop".equals(choice.get("finish_reason"))
                && choice.get("message") instanceof Map<?, ?> message
                && message.get("content") instanceof String content) {
            return content;
        }
        throw new IOException("Model provider returned no complete answer");
    }
}
