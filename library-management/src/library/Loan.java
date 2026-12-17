package library;

import java.time.Instant;

public record Loan(String patronId, Book book, Instant checkout, Instant returned) {
    public boolean active() {
        return returned == null;
    }

    Loan close() {
        return new Loan(patronId, book, checkout, Instant.now());
    }
}
