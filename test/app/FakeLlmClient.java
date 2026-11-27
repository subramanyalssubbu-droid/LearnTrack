package app;

import java.util.concurrent.atomic.AtomicInteger;
import parser.LlmClient;

final class FakeLlmClient implements LlmClient {
    private final String reply;
    private final AtomicInteger calls = new AtomicInteger();
    private volatile String instructions;

    FakeLlmClient(String reply) { this.reply = reply; }
    int calls() { return calls.get(); }
    String instructions() { return instructions; }

    @Override public String complete(String instructions, String input) {
        this.instructions = instructions;
        calls.incrementAndGet();
        return reply;
    }
}
