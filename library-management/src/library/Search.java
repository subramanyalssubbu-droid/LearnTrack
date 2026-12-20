package library;

import java.util.Locale;

@FunctionalInterface
public interface Search {
    boolean matches(Book book, String query);

    Search TITLE = (book, query) -> contains(book.title(), query);
    Search AUTHOR = (book, query) -> contains(book.author(), query);
    Search ISBN = (book, query) -> book.isbn().equals(query);

    private static boolean contains(String field, String query) {
        return field.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT));
    }
}
