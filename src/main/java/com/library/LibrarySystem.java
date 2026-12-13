package com.library;

import com.library.model.Book;
import com.library.model.Branch;
import com.library.model.Patron;
import com.library.model.TransferRecord;
import com.library.observer.EmailNotificationListener;
import com.library.observer.PatronInboxListener;
import com.library.recommendation.CollaborativeFilteringStrategy;
import com.library.recommendation.ContentBasedStrategy;
import com.library.recommendation.PopularityStrategy;
import com.library.repository.CopyRepository;
import com.library.repository.LoanRepository;
import com.library.repository.Repository;
import com.library.repository.ReservationRepository;
import com.library.repository.memory.InMemoryCopyRepository;
import com.library.repository.memory.InMemoryLoanRepository;
import com.library.repository.memory.InMemoryRepository;
import com.library.repository.memory.InMemoryReservationRepository;
import com.library.service.BookService;
import com.library.service.InventoryService;
import com.library.service.LendingService;
import com.library.service.PatronService;
import com.library.service.RecommendationService;
import com.library.service.ReservationService;
import com.library.service.TransferService;

import java.time.Clock;
import java.util.List;

/**
 * Composition root: the only place that knows which concrete repositories, listeners and strategies are used.
 * Everything else receives its collaborators through constructors (Dependency Inversion).
 */
public class LibrarySystem {
    private final BookService bookService;
    private final PatronService patronService;
    private final LendingService lendingService;
    private final InventoryService inventoryService;
    private final ReservationService reservationService;
    private final TransferService transferService;
    private final RecommendationService recommendationService;

    public LibrarySystem() {
        this(Clock.systemDefaultZone());
    }

    /** The clock is injectable so that tests can simulate overdue loans without waiting. */
    public LibrarySystem(Clock clock) {
        Repository<String, Book> books = new InMemoryRepository<>(Book::getIsbn);
        Repository<String, Patron> patrons = new InMemoryRepository<>(Patron::getPatronId);
        Repository<String, Branch> branches = new InMemoryRepository<>(Branch::getBranchId);
        Repository<String, TransferRecord> transfers = new InMemoryRepository<>(TransferRecord::getTransferId);
        CopyRepository copies = new InMemoryCopyRepository();
        LoanRepository loans = new InMemoryLoanRepository();
        ReservationRepository reservations = new InMemoryReservationRepository();

        this.bookService = new BookService(books, copies);
        this.patronService = new PatronService(patrons);
        this.reservationService = new ReservationService(reservations, books, patrons, copies, clock);
        this.reservationService.addListener(new PatronInboxListener());
        this.reservationService.addListener(new EmailNotificationListener());
        this.inventoryService = new InventoryService(branches, books, copies, reservationService);
        this.lendingService = new LendingService(patrons, copies, loans, reservationService, clock);
        this.transferService = new TransferService(branches, copies, transfers, reservationService);
        this.recommendationService = new RecommendationService(patronService, List.of(
                new CollaborativeFilteringStrategy(patrons, books),
                new ContentBasedStrategy(books),
                new PopularityStrategy(patrons, books)));
    }

    public BookService books() {
        return bookService;
    }

    public PatronService patrons() {
        return patronService;
    }

    public LendingService lending() {
        return lendingService;
    }

    public InventoryService inventory() {
        return inventoryService;
    }

    public ReservationService reservations() {
        return reservationService;
    }

    public TransferService transfers() {
        return transferService;
    }

    public RecommendationService recommendations() {
        return recommendationService;
    }
}
