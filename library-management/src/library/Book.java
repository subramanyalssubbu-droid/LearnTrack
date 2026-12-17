package library;

public record Book(String isbn, String title, String author, int year) {
    public Book {
        isbn = required(isbn);
        title = required(title);
        author = required(author);
        if (year < 1 || year > 9999) throw new IllegalArgumentException("Invalid year");
    }

    static String required(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Missing field");
        return value.strip();
    }
}
