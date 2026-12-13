package com.library;

import com.library.exception.BusinessRuleException;
import com.library.exception.DuplicateEntityException;
import com.library.exception.EntityNotFoundException;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.model.Branch;
import com.library.model.CopyStatus;
import com.library.model.LoanRecord;
import com.library.model.Patron;
import com.library.model.PatronType;
import com.library.model.Reservation;
import com.library.model.ReservationStatus;
import com.library.search.SearchType;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Dependency-free test suite (plain Java, no JUnit) so the project builds and tests offline with only a JDK.
 * Run with scripts/test.sh - exits non-zero if any test fails.
 */
public class LibraryTests {
    private static final String CC = "9780132350884";
    private static final String EJ = "9780134685991";
    private static final String DUNE = "9780441172719";
    private static final String FOUNDATION = "9780553293357";

    private static int passed;
    private static final List<String> failures = new ArrayList<>();

    /** Clock that tests can move forward to simulate overdue loans. */
    static class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T10:00:00Z");

        void advanceDays(long days) {
            now = now.plusSeconds(days * 86_400);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    /** Library with 2 branches, 3 titles (Clean Code x1, Effective Java x2 @ main, Dune x1 @ main). */
    static class Fixture {
        final MutableClock clock = new MutableClock();
        final LibrarySystem lib = new LibrarySystem(clock);
        final Branch main = lib.inventory().addBranch("Main", "1 Main St");
        final Branch east = lib.inventory().addBranch("East", "2 East St");

        Fixture() {
            addBook(CC, "Clean Code", "Robert C. Martin", 2008, "Software");
            addBook(EJ, "Effective Java", "Joshua Bloch", 2018, "Software");
            addBook(DUNE, "Dune", "Frank Herbert", 1965, "Sci-Fi");
            addBook(FOUNDATION, "Foundation", "Isaac Asimov", 1951, "Sci-Fi");
            lib.inventory().addCopies(CC, main.getBranchId(), 1);
            lib.inventory().addCopies(EJ, main.getBranchId(), 2);
            lib.inventory().addCopies(DUNE, main.getBranchId(), 1);
            lib.inventory().addCopies(FOUNDATION, main.getBranchId(), 1);
        }

        void addBook(String isbn, String title, String author, int year, String genre) {
            lib.books().addBook(Book.builder().isbn(isbn).title(title).author(author)
                    .publicationYear(year).genre(genre).build());
        }

        Patron patron(PatronType type, String name) {
            return lib.patrons().registerPatron(type, name, name.toLowerCase() + "@example.com", "555");
        }

        String copyOf(String isbn) {
            return lib.inventory().getAvailableCopies(isbn).get(0).getCopyId();
        }
    }

    public static void main(String[] args) {
        // ---- books ----
        test("add book rejects duplicate ISBN", () -> {
            Fixture f = new Fixture();
            assertThrows(DuplicateEntityException.class, () -> f.addBook(CC, "Other", "X", 2000, "G"));
        });
        test("ISBN is normalised (hyphens ignored) and validated", () -> {
            Fixture f = new Fixture();
            assertEquals("Clean Code", f.lib.books().getBook("978-0-13-235088-4").getTitle());
            assertThrows(IllegalArgumentException.class, () -> f.addBook("123", "Bad", "X", 2000, "G"));
        });
        test("update book changes only supplied fields", () -> {
            Fixture f = new Fixture();
            f.lib.books().updateBook(CC, "Clean Code 2nd Ed", null, 2020, null);
            Book b = f.lib.books().getBook(CC);
            assertEquals("Clean Code 2nd Ed", b.getTitle());
            assertEquals(2020, b.getPublicationYear());
            assertEquals("Robert C. Martin", b.getAuthor());
        });
        test("search by title / author / isbn", () -> {
            Fixture f = new Fixture();
            assertEquals(1, f.lib.books().search(SearchType.TITLE, "effective").size());
            assertEquals(1, f.lib.books().search(SearchType.AUTHOR, "HERBERT").size());
            assertEquals(1, f.lib.books().search(SearchType.ISBN, "978-0-441-17271-9").size());
            assertEquals(0, f.lib.books().search(SearchType.TITLE, "nothing").size());
            assertEquals(0, f.lib.books().search(SearchType.TITLE, "  ").size());
        });
        test("remove book deletes its copies when all are on shelf", () -> {
            Fixture f = new Fixture();
            f.lib.books().removeBook(EJ);
            assertThrows(EntityNotFoundException.class, () -> f.lib.books().getBook(EJ));
            assertEquals(0, f.lib.inventory().getAvailableCopies(EJ).size());
        });
        test("remove book is blocked while a copy is borrowed", () -> {
            Fixture f = new Fixture();
            Patron p = f.patron(PatronType.REGULAR, "Ann");
            f.lib.lending().checkoutByIsbn(p.getPatronId(), EJ, f.main.getBranchId());
            assertThrows(BusinessRuleException.class, () -> f.lib.books().removeBook(EJ));
        });

        // ---- patrons ----
        test("patron types apply different lending policies", () -> {
            Fixture f = new Fixture();
            assertEquals(3, f.patron(PatronType.STUDENT, "S").getMaxActiveLoans());
            assertEquals(5, f.patron(PatronType.REGULAR, "R").getMaxActiveLoans());
            assertEquals(10, f.patron(PatronType.PREMIUM, "P").getMaxActiveLoans());
        });
        test("update patron details", () -> {
            Fixture f = new Fixture();
            Patron p = f.patron(PatronType.REGULAR, "Ann");
            f.lib.patrons().updatePatron(p.getPatronId(), "Anna", "anna@x.org", null);
            assertEquals("Anna", p.getName());
            assertEquals("anna@x.org", p.getEmail());
            assertThrows(IllegalArgumentException.class,
                    () -> f.lib.patrons().updatePatron(p.getPatronId(), null, "not-an-email", null));
        });

        // ---- lending ----
        test("checkout then return updates status, loan and history", () -> {
            Fixture f = new Fixture();
            Patron p = f.patron(PatronType.REGULAR, "Ann");
            LoanRecord loan = f.lib.lending().checkoutByIsbn(p.getPatronId(), CC, f.main.getBranchId());
            assertEquals(21L, java.time.temporal.ChronoUnit.DAYS.between(loan.getCheckoutDate(), loan.getDueDate()));
            assertEquals(0, f.lib.inventory().getAvailableCopies(CC).size());
            assertEquals(1, f.lib.inventory().getBorrowedCopies().size());
            f.lib.lending().returnCopy(loan.getCopyId());
            assertEquals(1, f.lib.inventory().getAvailableCopies(CC).size());
            assertEquals(1, f.lib.patrons().getBorrowingHistory(p.getPatronId()).size());
            assertTrue(!loan.isActive());
        });
        test("cannot check out a copy that is already borrowed", () -> {
            Fixture f = new Fixture();
            Patron a = f.patron(PatronType.REGULAR, "Ann");
            Patron b = f.patron(PatronType.REGULAR, "Ben");
            LoanRecord loan = f.lib.lending().checkoutByIsbn(a.getPatronId(), CC, f.main.getBranchId());
            assertThrows(BusinessRuleException.class, () -> f.lib.lending().checkout(b.getPatronId(), loan.getCopyId()));
        });
        test("loan limit is enforced per patron type", () -> {
            Fixture f = new Fixture();
            Patron s = f.patron(PatronType.STUDENT, "Stu");
            f.lib.lending().checkoutByIsbn(s.getPatronId(), CC, f.main.getBranchId());
            f.lib.lending().checkoutByIsbn(s.getPatronId(), EJ, f.main.getBranchId());
            f.lib.lending().checkoutByIsbn(s.getPatronId(), DUNE, f.main.getBranchId());
            assertThrows(BusinessRuleException.class,
                    () -> f.lib.lending().checkoutByIsbn(s.getPatronId(), FOUNDATION, f.main.getBranchId()));
        });
        test("returning a copy that is not on loan fails", () -> {
            Fixture f = new Fixture();
            assertThrows(BusinessRuleException.class, () -> f.lib.lending().returnCopy(f.copyOf(CC)));
        });
        test("unknown patron / copy are reported", () -> {
            Fixture f = new Fixture();
            assertThrows(EntityNotFoundException.class, () -> f.lib.lending().checkout("PAT-9999", f.copyOf(CC)));
            Patron p = f.patron(PatronType.REGULAR, "Ann");
            assertThrows(EntityNotFoundException.class, () -> f.lib.lending().checkout(p.getPatronId(), "CP-9999"));
        });
        test("overdue loans are detected using the injected clock", () -> {
            Fixture f = new Fixture();
            Patron s = f.patron(PatronType.STUDENT, "Stu"); // 14-day loans
            f.lib.lending().checkoutByIsbn(s.getPatronId(), CC, f.main.getBranchId());
            f.clock.advanceDays(14);
            assertEquals(0, f.lib.lending().getOverdueLoans().size());
            f.clock.advanceDays(3);
            assertEquals(1, f.lib.lending().getOverdueLoans().size());
            assertEquals(3L, f.lib.lending().getOverdueLoans().get(0).daysOverdue(java.time.LocalDate.now(f.clock)));
        });

        // ---- inventory ----
        test("inventory summary tracks available vs borrowed", () -> {
            Fixture f = new Fixture();
            Patron p = f.patron(PatronType.REGULAR, "Ann");
            f.lib.lending().checkoutByIsbn(p.getPatronId(), EJ, f.main.getBranchId());
            var s = f.lib.inventory().getSummary(EJ);
            assertEquals(2L, s.total());
            assertEquals(1L, s.available());
            assertEquals(1L, s.borrowed());
        });

        // ---- reservations + observer ----
        test("reserve requires that no copy is available", () -> {
            Fixture f = new Fixture();
            Patron p = f.patron(PatronType.REGULAR, "Ann");
            assertThrows(BusinessRuleException.class, () -> f.lib.reservations().reserve(p.getPatronId(), CC));
        });
        test("returned copy is held for first reservation and patron is notified", () -> {
            Fixture f = new Fixture();
            Patron a = f.patron(PatronType.REGULAR, "Ann");
            Patron b = f.patron(PatronType.REGULAR, "Ben");
            Patron c = f.patron(PatronType.REGULAR, "Cat");
            LoanRecord loan = f.lib.lending().checkoutByIsbn(a.getPatronId(), CC, f.main.getBranchId());
            Reservation rb = f.lib.reservations().reserve(b.getPatronId(), CC);
            f.lib.reservations().reserve(c.getPatronId(), CC);

            f.lib.lending().returnCopy(loan.getCopyId());

            assertEquals(ReservationStatus.READY, rb.getStatus());
            assertEquals(1, b.getNotifications().size());
            assertEquals(0, c.getNotifications().size()); // FIFO: Cat is still waiting
            BookCopy copy = f.lib.inventory().getCopiesAtBranch(f.main.getBranchId()).stream()
                    .filter(x -> x.getIsbn().equals(CC)).findFirst().orElseThrow();
            assertEquals(CopyStatus.RESERVED, copy.getStatus());
            assertThrows(BusinessRuleException.class, () -> f.lib.lending().checkout(c.getPatronId(), copy.getCopyId()));
            f.lib.lending().checkout(b.getPatronId(), copy.getCopyId());
            assertEquals(ReservationStatus.FULFILLED, rb.getStatus());
        });
        test("cancelling a READY reservation passes the copy to the next in queue", () -> {
            Fixture f = new Fixture();
            Patron a = f.patron(PatronType.REGULAR, "Ann");
            Patron b = f.patron(PatronType.REGULAR, "Ben");
            Patron c = f.patron(PatronType.REGULAR, "Cat");
            LoanRecord loan = f.lib.lending().checkoutByIsbn(a.getPatronId(), CC, f.main.getBranchId());
            Reservation rb = f.lib.reservations().reserve(b.getPatronId(), CC);
            Reservation rc = f.lib.reservations().reserve(c.getPatronId(), CC);
            f.lib.lending().returnCopy(loan.getCopyId());
            f.lib.reservations().cancel(rb.getReservationId());
            assertEquals(ReservationStatus.CANCELLED, rb.getStatus());
            assertEquals(ReservationStatus.READY, rc.getStatus());
            assertEquals(1, c.getNotifications().size());
        });
        test("adding a copy or a transfer arrival serves waiting reservations", () -> {
            Fixture f = new Fixture();
            Patron a = f.patron(PatronType.REGULAR, "Ann");
            Patron b = f.patron(PatronType.REGULAR, "Ben");
            f.lib.lending().checkoutByIsbn(a.getPatronId(), CC, f.main.getBranchId());
            Reservation r = f.lib.reservations().reserve(b.getPatronId(), CC);
            f.lib.inventory().addCopies(CC, f.east.getBranchId(), 1);
            assertEquals(ReservationStatus.READY, r.getStatus());
        });
        test("duplicate reservation by same patron is rejected", () -> {
            Fixture f = new Fixture();
            Patron a = f.patron(PatronType.REGULAR, "Ann");
            Patron b = f.patron(PatronType.REGULAR, "Ben");
            f.lib.lending().checkoutByIsbn(a.getPatronId(), CC, f.main.getBranchId());
            f.lib.reservations().reserve(b.getPatronId(), CC);
            assertThrows(BusinessRuleException.class, () -> f.lib.reservations().reserve(b.getPatronId(), CC));
        });
        test("a failing listener does not stop other listeners", () -> {
            Fixture f = new Fixture();
            f.lib.reservations().addListener((r, p, b, c) -> {
                throw new IllegalStateException("boom");
            });
            Patron a = f.patron(PatronType.REGULAR, "Ann");
            Patron b = f.patron(PatronType.REGULAR, "Ben");
            LoanRecord loan = f.lib.lending().checkoutByIsbn(a.getPatronId(), CC, f.main.getBranchId());
            f.lib.reservations().reserve(b.getPatronId(), CC);
            f.lib.lending().returnCopy(loan.getCopyId());
            assertEquals(1, b.getNotifications().size());
        });

        // ---- transfers ----
        test("transfer moves a copy between branches via IN_TRANSIT", () -> {
            Fixture f = new Fixture();
            String copyId = f.copyOf(DUNE);
            var record = f.lib.transfers().initiateTransfer(copyId, f.east.getBranchId());
            assertEquals(1L, f.lib.inventory().getSummary(DUNE).inTransit());
            f.lib.transfers().completeTransfer(record.getTransferId());
            assertEquals(1, f.lib.inventory().getCopiesAtBranch(f.east.getBranchId()).size());
            assertEquals(1L, f.lib.inventory().getSummary(DUNE).available());
        });
        test("cannot transfer a borrowed copy or to the same branch", () -> {
            Fixture f = new Fixture();
            Patron a = f.patron(PatronType.REGULAR, "Ann");
            LoanRecord loan = f.lib.lending().checkoutByIsbn(a.getPatronId(), DUNE, f.main.getBranchId());
            assertThrows(BusinessRuleException.class,
                    () -> f.lib.transfers().initiateTransfer(loan.getCopyId(), f.east.getBranchId()));
            assertThrows(BusinessRuleException.class,
                    () -> f.lib.transfers().initiateTransfer(f.copyOf(EJ), f.main.getBranchId()));
        });

        // ---- recommendations ----
        test("collaborative filtering recommends what similar patrons borrowed", () -> {
            Fixture f = new Fixture();
            Patron a = f.patron(PatronType.PREMIUM, "Ann");
            Patron b = f.patron(PatronType.PREMIUM, "Ben");
            LoanRecord ccLoan = f.lib.lending().checkoutByIsbn(a.getPatronId(), CC, f.main.getBranchId());
            f.lib.lending().checkoutByIsbn(a.getPatronId(), DUNE, f.main.getBranchId());
            f.lib.lending().returnCopy(ccLoan.getCopyId());
            f.lib.lending().checkoutByIsbn(b.getPatronId(), CC, f.main.getBranchId());
            List<Book> recs = f.lib.recommendations().recommend(b.getPatronId(), 1);
            assertEquals(1, recs.size());
            assertEquals(DUNE, recs.get(0).getIsbn()); // Ann shares Clean Code with Ben and also read Dune
        });
        test("content-based recommendations use declared genre preferences", () -> {
            Fixture f = new Fixture();
            Patron c = f.patron(PatronType.REGULAR, "Cat");
            f.lib.patrons().addPreferredGenre(c.getPatronId(), "Sci-Fi");
            List<Book> recs = f.lib.recommendations().recommend(c.getPatronId(), 2);
            assertEquals(List.of(DUNE, FOUNDATION), recs.stream().map(Book::getIsbn).toList());
        });
        test("recommendations never include books already borrowed; cold start falls back to popularity", () -> {
            Fixture f = new Fixture();
            Patron a = f.patron(PatronType.PREMIUM, "Ann");
            Patron d = f.patron(PatronType.PREMIUM, "Dan"); // no history, no preferences
            f.lib.lending().checkoutByIsbn(a.getPatronId(), CC, f.main.getBranchId());
            f.lib.lending().checkoutByIsbn(a.getPatronId(), DUNE, f.main.getBranchId());
            List<String> forDan = f.lib.recommendations().recommend(d.getPatronId(), 5).stream()
                    .map(Book::getIsbn).toList();
            assertTrue(forDan.contains(CC) && forDan.contains(DUNE));
            List<String> forAnn = f.lib.recommendations().recommend(a.getPatronId(), 5).stream()
                    .map(Book::getIsbn).toList();
            assertTrue(!forAnn.contains(CC) && !forAnn.contains(DUNE));
        });
        System.out.println();
        System.out.println(passed + " passed, " + failures.size() + " failed");
        failures.forEach(m -> System.out.println("  FAIL " + m));
        System.exit(failures.isEmpty() ? 0 : 1);
    }

    // ---- tiny test harness ----
    private static void test(String name, Runnable body) {
        try {
            body.run();
            passed++;
            System.out.println("  ok   " + name);
        } catch (Throwable t) {
            failures.add(name + " -> " + t);
            System.out.println("  FAIL " + name + " -> " + t);
        }
    }

    private static void assertTrue(boolean condition) {
        if (!condition) {
            throw new AssertionError("expected true");
        }
    }

    private static void assertEquals(Object expected, Object actual) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void assertThrows(Class<? extends Throwable> type, Runnable body) {
        try {
            body.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            throw new AssertionError("expected " + type.getSimpleName() + " but got " + t);
        }
        throw new AssertionError("expected " + type.getSimpleName() + " but nothing was thrown");
    }
}
