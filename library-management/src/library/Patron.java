package library;

public record Patron(String id, String name) {
    public Patron {
        id = Book.required(id);
        name = Book.required(name);
    }
}
