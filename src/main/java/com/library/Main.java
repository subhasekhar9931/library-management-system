package com.library;

import com.library.exception.LibraryException;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Branch;
import com.library.model.LoanRecord;
import com.library.model.Patron;
import com.library.model.PatronType;
import com.library.model.Reservation;
import com.library.search.SearchType;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.logging.LogManager;

/** End-to-end walkthrough of every requirement and optional extension. Read the console output and logs/library.log. */
public class Main {
    private static final String CLEAN_CODE = "9780132350884";
    private static final String EFFECTIVE_JAVA = "9780134685991";
    private static final String DESIGN_PATTERNS = "9780201633610";
    private static final String DUNE = "9780441172719";
    private static final String HITCHHIKER = "9780345391803";
    private static final String FOUNDATION = "9780553293357";

    public static void main(String[] args) throws IOException {
        configureLogging();
        LibrarySystem lib = new LibrarySystem();

        section("1. Book management (add / update / search)");
        lib.books().addBook(book(CLEAN_CODE, "Clean Code", "Robert C. Martin", 2008, "Software"));
        lib.books().addBook(book(EFFECTIVE_JAVA, "Effective Java", "Joshua Bloch", 2018, "Software"));
        lib.books().addBook(book(DESIGN_PATTERNS, "Design Patterns", "Erich Gamma", 1994, "Software"));
        lib.books().addBook(book(DUNE, "Dune", "Frank Herbert", 1965, "Sci-Fi"));
        lib.books().addBook(book(HITCHHIKER, "The Hitchhiker's Guide to the Galaxy", "Douglas Adams", 1979, "Sci-Fi"));
        lib.books().addBook(book(FOUNDATION, "Foundation", "Isaac Asimov", 1951, "Sci-Fi"));
        lib.books().updateBook(CLEAN_CODE, null, null, null, "Programming");
        attempt("Add duplicate ISBN", () ->
                lib.books().addBook(book(CLEAN_CODE, "Clean Code (dup)", "Someone", 2020, "Software")));
        print("Search TITLE 'java'", lib.books().search(SearchType.TITLE, "java"));
        print("Search AUTHOR 'herbert'", lib.books().search(SearchType.AUTHOR, "herbert"));
        print("Search ISBN 978-0-553-29335-7", lib.books().search(SearchType.ISBN, "978-0-553-29335-7"));

        section("2. Multi-branch inventory");
        Branch central = lib.inventory().addBranch("Central Library", "1 Main St");
        Branch east = lib.inventory().addBranch("East Branch", "42 East Ave");
        for (Book b : lib.books().getAllBooks()) {
            lib.inventory().addCopies(b.getIsbn(), central.getBranchId(), 1);
        }
        lib.inventory().addCopies(DUNE, east.getBranchId(), 1);
        lib.inventory().getFullReport().forEach(s -> System.out.println("  " + s));

        section("3. Patron management");
        Patron alice = lib.patrons().registerPatron(PatronType.PREMIUM, "Alice", "alice@example.com", "555-0101");
        Patron bob = lib.patrons().registerPatron(PatronType.STUDENT, "Bob", "bob@example.com", "555-0102");
        Patron cara = lib.patrons().registerPatron(PatronType.REGULAR, "Cara", "cara@example.com", "555-0103");
        lib.patrons().updatePatron(bob.getPatronId(), null, "bob.new@example.com", null);
        lib.patrons().addPreferredGenre(cara.getPatronId(), "Sci-Fi");
        lib.patrons().getAllPatrons().forEach(p -> System.out.println("  " + p + " <" + p.getEmail() + ">, max loans "
                + p.getMaxActiveLoans() + ", " + p.getLoanPeriodDays() + " days"));

        section("4. Lending (checkout, return, rules)");
        String cb = central.getBranchId();
        lib.lending().checkoutByIsbn(alice.getPatronId(), CLEAN_CODE, cb);
        lib.lending().checkoutByIsbn(alice.getPatronId(), EFFECTIVE_JAVA, cb);
        attempt("Bob borrows Clean Code (already out)", () ->
                lib.lending().checkoutByIsbn(bob.getPatronId(), CLEAN_CODE, cb));
        lib.lending().checkoutByIsbn(bob.getPatronId(), DUNE, cb);
        lib.lending().checkoutByIsbn(bob.getPatronId(), FOUNDATION, cb);
        lib.lending().checkoutByIsbn(bob.getPatronId(), HITCHHIKER, cb);
        attempt("Bob (student, limit 3) borrows a 4th book", () ->
                lib.lending().checkoutByIsbn(bob.getPatronId(), DESIGN_PATTERNS, cb));
        System.out.println("Borrowed copies now:");
        lib.inventory().getBorrowedCopies().forEach(c -> System.out.println("  - " + c));

        section("5. Reservation + Observer notifications");
        Reservation reservation = lib.reservations().reserve(cara.getPatronId(), CLEAN_CODE);
        System.out.println("  Created " + reservation);
        BookCopy cleanCodeCopy = lib.inventory().getBorrowedCopies().stream()
                .filter(c -> c.getIsbn().equals(CLEAN_CODE)).findFirst().orElseThrow();
        lib.lending().returnCopy(cleanCodeCopy.getCopyId());
        System.out.println("  Copy status after return: " + cleanCodeCopy);
        attempt("Bob tries to take the copy held for Cara", () ->
                lib.lending().checkout(bob.getPatronId(), cleanCodeCopy.getCopyId()));
        lib.lending().checkout(cara.getPatronId(), cleanCodeCopy.getCopyId());
        System.out.println("  Cara's inbox: " + cara.getNotifications());
        System.out.println("  Reservation now: " + lib.reservations().getReservation(reservation.getReservationId()));

        section("6. Transferring a book between branches");
        BookCopy patternsCopy = lib.inventory().getAvailableCopies(DESIGN_PATTERNS).get(0);
        lib.transfers().transfer(patternsCopy.getCopyId(), east.getBranchId());
        System.out.println("  " + patternsCopy);

        section("7. Inventory report");
        lib.inventory().getFullReport().forEach(s -> System.out.println("  " + s));

        section("8. Borrowing history");
        for (Patron p : List.of(alice, bob, cara)) {
            System.out.println("  " + p.getName() + ":");
            lib.patrons().getBorrowingHistory(p.getPatronId()).forEach(l -> System.out.println("    " + l));
        }

        section("9. Recommendations");
        lib.lending().returnCopy(lib.lending().getActiveLoans().stream()
                .filter(l -> l.getPatronId().equals(bob.getPatronId()) && l.getIsbn().equals(DUNE))
                .map(LoanRecord::getCopyId).findFirst().orElseThrow());
        for (Patron p : List.of(alice, bob, cara)) {
            print("For " + p.getName(), lib.recommendations().recommend(p.getPatronId(), 3));
        }
    }

    private static Book book(String isbn, String title, String author, int year, String genre) {
        return Book.builder().isbn(isbn).title(title).author(author).publicationYear(year).genre(genre).build();
    }

    private static void attempt(String description, Runnable action) {
        try {
            action.run();
            System.out.println("  " + description + " -> OK");
        } catch (LibraryException e) {
            System.out.println("  " + description + " -> REJECTED: " + e.getMessage());
        }
    }

    private static void section(String title) {
        System.out.println("\n===== " + title + " =====");
    }

    private static void print(String label, List<?> items) {
        System.out.println(label + ":");
        if (items.isEmpty()) {
            System.out.println("  (none)");
        }
        items.forEach(i -> System.out.println("  - " + i));
    }

    private static void configureLogging() throws IOException {
        try (InputStream in = Main.class.getResourceAsStream("/logging.properties")) {
            if (in != null) {
                new File("logs").mkdirs();
                LogManager.getLogManager().readConfiguration(in);
            }
        }
    }
}
