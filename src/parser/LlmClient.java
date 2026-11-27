package parser;

@FunctionalInterface
public interface LlmClient {
    String complete(String instructions, String input) throws Exception;
}
