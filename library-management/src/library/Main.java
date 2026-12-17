package library;

import java.util.*;
import java.util.function.Consumer;
import java.util.logging.Logger;

public final class Main {
    private static final Logger LOG = Logger.getLogger(Main.class.getName());
    private final Library library = new Library();
    private final Map<String, Command> commands = new LinkedHashMap<>();

    private record Command(String usage, Consumer<String[]> action) {
        void execute(String[] fields) {
            if (fields.length != usage.split("[|]").length)
                throw new IllegalArgumentException("Use " + usage);
            action.accept(fields);
        }
    }

    private void bind(String usage, Consumer<String[]> action) {
        commands.put(usage.split("[|]")[0], new Command(usage, action));
    }

    private static Book book(String[] f) {
        return new Book(f[1], f[2], f[3], Integer.parseInt(f[4]));
    }

    private void find(Search strategy, String query) {
        var results = library.search(strategy, query);
        if (results.isEmpty()) System.out.println("No matches");
        results.forEach(System.out::println);
    }

    private Main() {
        bind("add|isbn|title|author|year|copies", f -> library.add(book(f), Integer.parseInt(f[5])));
        bind("edit|isbn|title|author|year|copies", f -> library.update(book(f), Integer.parseInt(f[5])));
        bind("remove|isbn", f -> library.remove(f[1]));
        bind("title|query", f -> find(Search.TITLE, f[1]));
        bind("author|query", f -> find(Search.AUTHOR, f[1]));
        bind("isbn|query", f -> find(Search.ISBN, f[1]));
        bind("list", f -> find((book, query) -> true, "*"));
        bind("register|id|name", f -> library.register(new Patron(f[1], f[2])));
        bind("rename|id|name", f -> library.update(new Patron(f[1], f[2])));
        bind("history|id", f -> {
            System.out.println(library.patron(f[1]));
            for (Loan loan : library.history(f[1])) {
                String status = loan.active() ? "On loan" : "Returned " + loan.returned();
                System.out.println(status + " | " + loan.book() + " | Checked out " + loan.checkout());
            }
        });
        bind("checkout|id|isbn", f -> library.checkout(f[1], f[2]));
        bind("return|id|isbn", f -> library.giveBack(f[1], f[2]));
        bind("help", f -> help());
    }

    private void help() {
        System.out.println("Enter one command per line. Separate fields with |");
        commands.values().forEach(c -> System.out.println(c.usage()));
        System.out.println("quit");
    }

    public static void main(String[] args) {
        Main app = new Main();
        app.help();
        Scanner input = new Scanner(System.in);
        while (input.hasNextLine()) {
            String line = input.nextLine().strip();
            if (line.equals("quit")) break;
            if (line.isEmpty()) continue;
            String[] fields = line.split("[|]", -1);
            Arrays.setAll(fields, i -> fields[i].strip());
            try {
                Command command = app.commands.get(fields[0]);
                if (command == null) throw new IllegalArgumentException("Unknown command. Type help");
                command.execute(fields);
                System.out.println("OK");
            } catch (NumberFormatException ex) {
                LOG.warning("Malformed numeric field");
                System.out.println("Error: Enter whole numbers for year and copies");
            } catch (IllegalArgumentException ex) {
                LOG.warning("Command rejected");
                System.out.println("Error: " + ex.getMessage());
            }
        }
    }
}
