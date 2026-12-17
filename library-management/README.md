# Library Management System

A single-user Java 17 console application for managing a library desk. It starts empty and discards all data on exit. Only the JDK is required.

## Run

In IntelliJ IDEA, open the extracted LibraryManagement folder. Set the project SDK to JDK 17, mark src as Sources Root, then open src/library/Main.java and run Main.main.

From the project root in a POSIX shell, run

```sh
javac --release 17 -d out src/library/*.java
java -cp out library.Main
```

With Make installed, use `make run`. Type `help` for all commands and `quit` to exit. Use lowercase commands and separate fields with a vertical bar. Spaces around fields are trimmed. Fields cannot contain a vertical bar.

## Try a loan

Paste these lines into the running console.

```text
add|9780441172719|Dune|Frank Herbert|1965|1
register|p1|Ana
register|p2|Ben
checkout|p1|9780441172719
checkout|p2|9780441172719
isbn|9780441172719
return|p1|9780441172719
history|p1
checkout|p2|9780441172719
title|dun
quit
```

Ben's first attempt fails with “No copies available”. The ISBN search shows zero available and one borrowed. Ana's history records the return with UTC timestamps. Ben's second attempt succeeds.

## Rules

- Each ISBN identifies one edition. Copies are interchangeable. ISBN and patron ID are exact, case-sensitive, nonblank keys. ISBN checksums are outside scope. Years range from 1 through 9999.
- Use edit to replace metadata and set the total copy count. Keep at least one copy and enough to cover active loans. Remove an edition only after all returns. Use rename to update a patron's name.
- One active loan per patron per ISBN. Only the matching patron can return it. A loan retains the book details at checkout even after catalog changes.
- Title and author searches match case-insensitive substrings. ISBN search matches the whole key. The list command shows all stock.

## Design

```mermaid
classDiagram
    Main *-- Command
    Main --> Library
    Library --> Search : accepts
    Search --> Book : matches
    Library *-- Edition
    Edition --> Book
    Library *-- Patron
    Library *-- Loan
    Loan --> Book : snapshot
    Loan --> Patron : patronId
    Library ..> Stock : computes
    class Search {
        <<interface>>
        +matches(Book, String) boolean
    }
    class Library {
        +add(Book, int)
        +search(Search, String)
        +checkout(String, String)
        +giveBack(String, String)
        +history(String)
    }
```

**Strategy** lets the catalog accept any Search implementation. Adding a matching rule leaves the search loop unchanged. **Command** pairs each console action with its usage string. The registry drives help, argument-count checks and dispatch, keeping console parsing separate from lending rules.

Library owns the mutable collections. A LinkedHashMap preserves catalog order, a HashMap indexes patrons and an ArrayList preserves loan order. Immutable records protect the data exposed to callers. Counting active loans on demand avoids a second mutable counter at the cost of scanning history per edition. This suits a small, single-threaded catalog. Java logging writes successful loans and returns at INFO and rejected commands at WARNING to stderr. Fixed messages exclude input fields, patron details and exception text.

## Tests

Run `make test` or compile as above and run `sh test.sh` with a POSIX shell and grep. The script drives Main, checks output counts and exits nonzero on failure. It covers searches, patron changes, duplicate and unavailable loans, invalid returns, stock protection, reborrowing, retained history, removal malformed input and stderr privacy.

AI assistance was used to develop the code, tests and documentation.
