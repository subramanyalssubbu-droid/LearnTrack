package parser;

import exception.ServiceUnavailableException;

public final class ParserFactory {
    public record Strategies(TaskParser taskParser, BreakdownStrategy breakdownStrategy) {}

    private ParserFactory() {}

    public static Strategies offline() {
        return new Strategies(new RuleBasedTaskParser(), new RuleBasedBreakdownStrategy());
    }

    public static Strategies fromEnvironment() {
        String key = System.getenv("LLM_API_KEY");
        if (key == null || key.isBlank()) {
            return new Strategies((text, today) -> { throw missingKey(); }, task -> { throw missingKey(); });
        }
        String model = System.getenv().getOrDefault("LLM_MODEL", "gpt-4.1-mini");
        return withClient(new OpenAiLlmClient(key, model));
    }

    public static Strategies withClient(LlmClient client) {
        return new Strategies(new LlmTaskParser(client), new LlmBreakdownStrategy(client));
    }

    private static ServiceUnavailableException missingKey() {
        return new ServiceUnavailableException("LLM_API_KEY is missing");
    }
}
