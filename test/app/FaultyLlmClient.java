package app;

import java.net.http.HttpTimeoutException;
import parser.LlmClient;

final class FaultyLlmClient implements LlmClient {
    private final String badReply;

    FaultyLlmClient(String badReply) { this.badReply = badReply; }

    @Override public String complete(String instructions, String input) throws HttpTimeoutException {
        if (badReply == null) throw new HttpTimeoutException("Simulated timeout");
        return badReply;
    }
}
