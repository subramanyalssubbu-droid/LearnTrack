package library;

import java.time.Instant;
import java.util.*;
import java.util.logging.Logger;

public final class Library {
    private static final Logger LOG = Logger.getLogger(Library.class.getName());
    private final Map<String, Edition> catalog = new LinkedHashMap<>();
    private final Map<String, Patron> patrons = new HashMap<>();
    private final List<Loan> loans = new ArrayList<>();

    private record Edition(Book book, int total) {
        Edition {
            if (total < 1) throw new IllegalArgumentException("Copies must be positive");
        }
    }

    public record Stock(Book book, int available, long borrowed) {}

    public void add(Book book, int copies) {
        if (catalog.putIfAbsent(book.isbn(), new Edition(book, copies)) != null)
            throw new IllegalArgumentException("ISBN already exists");
    }

    public void update(Book book, int copies) {
        if (copies < stock(book.isbn()).borrowed())
            throw new IllegalArgumentException("Copies still on loan");
        catalog.put(book.isbn(), new Edition(book, copies));
    }

    public void remove(String isbn) {
        if (stock(isbn).borrowed() > 0) throw new IllegalArgumentException("Copies still on loan");
        catalog.remove(isbn);
    }

    private long borrowed(String isbn) {
        return loans.stream().filter(Loan::active)
                .filter(l -> l.book().isbn().equals(isbn)).count();
    }

    public Stock stock(String isbn) {
        Edition edition = catalog.get(isbn);
        if (edition == null) throw new IllegalArgumentException("Unknown ISBN");
        long count = borrowed(isbn);
        return new Stock(edition.book(), edition.total() - (int) count, count);
    }

    public List<Stock> search(Search strategy, String query) {
        String term = Book.required(query);
        return catalog.values().stream().map(Edition::book)
                .filter(book -> strategy.matches(book, term))
                .map(book -> stock(book.isbn())).toList();
    }

    public void register(Patron patron) {
        if (patrons.putIfAbsent(patron.id(), patron) != null)
            throw new IllegalArgumentException("Duplicate patron");
    }

    public void update(Patron patron) {
        if (patrons.replace(patron.id(), patron) == null)
            throw new IllegalArgumentException("Unknown patron");
    }

    public Patron patron(String id) {
        Patron patron = patrons.get(id);
        if (patron == null) throw new IllegalArgumentException("Unknown patron");
        return patron;
    }

    public List<Loan> history(String id) {
        patron(id);
        return loans.stream().filter(l -> l.patronId().equals(id)).toList();
    }

    public void checkout(String id, String isbn) {
        patron(id);
        Stock stock = stock(isbn);
        if (stock.available() == 0) throw new IllegalArgumentException("No copies available");
        if (history(id).stream().anyMatch(l -> l.active() && l.book().isbn().equals(isbn)))
            throw new IllegalArgumentException("Already borrowed");
        loans.add(new Loan(id, stock.book(), Instant.now(), null));
        LOG.info("Checkout completed");
    }

    public void giveBack(String id, String isbn) {
        patron(id);
        for (int i = 0; i < loans.size(); i++) {
            Loan loan = loans.get(i);
            if (loan.active() && loan.patronId().equals(id) && loan.book().isbn().equals(isbn)) {
                loans.set(i, loan.close());
                LOG.info("Return completed");
                return;
            }
        }
        throw new IllegalArgumentException("No matching active loan");
    }
}
