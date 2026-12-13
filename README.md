# Library Management System

An in-memory Library Management System written in **Java 17** that demonstrates OOP, SOLID principles
and design patterns. It covers all core requirements **and** all three optional extensions
(multi-branch + transfers, reservations + notifications, recommendations).

* **No external dependencies** – only a JDK 17+ is needed.
* **Logging** with `java.util.logging` (console + rolling file `logs/library.log`).
* **26 automated tests** (plain Java runner, no JUnit needed).

---

## Quick start

```bash
./scripts/run.sh     # builds and runs the end-to-end demo (com.library.Main)
./scripts/test.sh    # builds and runs the test-suite (non-zero exit code on failure)
```

Manual alternative:

```bash
mkdir out && javac -d out $(find src/main -name '*.java') && cp src/main/resources/* out/
java -cp out com.library.Main
```

`pom.xml` is also provided for IDE import (`mvn compile`, `mvn exec:java`).

---

## Requirements coverage

| Requirement | Where |
|---|---|
| Book class (title, author, ISBN, year) | `model.Book` (Builder, validation; ISBN normalised) |
| Add / remove / update books | `service.BookService` |
| Search by title, author, ISBN | `search.*` strategies, `BookService.search(...)` |
| Patron class, add / update | `model.Patron` (+ 3 subclasses), `service.PatronService` |
| Borrowing history | `Patron.getBorrowingHistory()`, `PatronService.getBorrowingHistory()` |
| Checkout / return | `service.LendingService` |
| Available vs borrowed tracking | `model.BookCopy` + `CopyStatus`, `service.InventoryService` (summaries/reports) |
| **Ext.** Multi-branch & transfers | `model.Branch`, `InventoryService`, `service.TransferService` |
| **Ext.** Reservations & notifications | `service.ReservationService`, `observer.*` |
| **Ext.** Recommendations | `recommendation.*`, `service.RecommendationService` |
| Logging | `java.util.logging` in every service (`logging.properties`) |

---

## Project layout

```
src/main/java/com/library
├── Main.java                     demo walkthrough of every feature
├── LibrarySystem.java            composition root (wires repositories, services, listeners, strategies)
├── model/                        Book, BookCopy, Patron (+Student/Regular/Premium), PatronFactory, LoanRecord,
│                                 Reservation, Branch, TransferRecord, enums
├── repository/                   Repository<K,T> + specialised interfaces
│   └── memory/                   in-memory (Map-backed) implementations
├── service/                      Book, Patron, Lending, Inventory, Reservation, Transfer, Recommendation services
├── search/                       SearchStrategy + Title/Author/Isbn strategies + SearchStrategyFactory
├── observer/                     ReservationListener + PatronInboxListener, EmailNotificationListener
├── recommendation/               RecommendationStrategy + ContentBased / CollaborativeFiltering / Popularity, TopK
├── exception/                    LibraryException → EntityNotFound / DuplicateEntity / BusinessRule
└── util/                         IdGenerator, Validation
src/main/resources/logging.properties
src/test/java/com/library/LibraryTests.java
scripts/                          build.sh, run.sh, test.sh
```

---

## Class diagrams

### 1. Domain model

```mermaid
classDiagram
    direction LR

    class Book {
        -String isbn
        -String title
        -String author
        -int publicationYear
        -String genre
        +builder() Builder
    }
    class BookCopy {
        -String copyId
        -String isbn
        -String branchId
        -CopyStatus status
        -String reservedForPatronId
        +markBorrowed()
        +markAvailable()
        +markReservedFor(patronId)
        +markInTransit()
        +arriveAt(branchId)
    }
    class CopyStatus {
        <<enumeration>>
        AVAILABLE
        BORROWED
        RESERVED
        IN_TRANSIT
    }
    class Branch {
        -String branchId
        -String name
        -String address
    }
    class Patron {
        <<abstract>>
        -String patronId
        -String name
        -String email
        -String phone
        -Set~String~ preferredGenres
        +getType() PatronType
        +getMaxActiveLoans() int
        +getLoanPeriodDays() int
        +getBorrowingHistory() List~LoanRecord~
        +receiveNotification(msg)
    }
    class StudentPatron
    class RegularPatron
    class PremiumPatron
    class PatronFactory {
        +create(type, id, name, email, phone) Patron$
    }
    class LoanRecord {
        -String loanId
        -LocalDate checkoutDate
        -LocalDate dueDate
        -LocalDate returnDate
        +isActive() boolean
        +isOverdue(today) boolean
    }
    class Reservation {
        -String reservationId
        -ReservationStatus status
        -String heldCopyId
        -LocalDateTime createdAt
    }
    class TransferRecord {
        -String transferId
        -String fromBranchId
        -String toBranchId
        -Status status
    }

    Patron <|-- StudentPatron
    Patron <|-- RegularPatron
    Patron <|-- PremiumPatron
    PatronFactory ..> Patron : creates
    Patron "1" o-- "*" LoanRecord : history
    Book "1" <-- "*" BookCopy : isbn
    Branch "1" <-- "*" BookCopy : located at
    BookCopy --> CopyStatus
    LoanRecord "*" --> "1" BookCopy : copyId
    Reservation "*" --> "1" Patron : patronId
    Reservation "*" --> "1" Book : isbn
    TransferRecord "*" --> "1" BookCopy : copyId
```

### 2. Services, repositories and wiring

```mermaid
classDiagram
    direction TB

    class LibrarySystem {
        <<composition root>>
    }
    class BookService
    class PatronService
    class LendingService
    class InventoryService
    class ReservationService
    class TransferService
    class RecommendationService

    class Repository {
        <<interface>>
        +save(entity)
        +findById(id) Optional
        +findAll() List
        +delete(id) boolean
        +exists(id) boolean
    }
    class CopyRepository {
        <<interface>>
        +findByIsbn(isbn)
        +findByBranch(branchId)
    }
    class LoanRepository {
        <<interface>>
        +findByPatron(id)
        +findActive()
    }
    class ReservationRepository {
        <<interface>>
        +findOpenByIsbn(isbn)
        +findByPatron(id)
    }
    class InMemoryRepository
    class InMemoryCopyRepository
    class InMemoryLoanRepository
    class InMemoryReservationRepository

    Repository <|-- CopyRepository
    Repository <|-- LoanRepository
    Repository <|-- ReservationRepository
    Repository <|.. InMemoryRepository
    InMemoryRepository <|-- InMemoryCopyRepository
    InMemoryRepository <|-- InMemoryLoanRepository
    InMemoryRepository <|-- InMemoryReservationRepository
    CopyRepository <|.. InMemoryCopyRepository
    LoanRepository <|.. InMemoryLoanRepository
    ReservationRepository <|.. InMemoryReservationRepository

    LibrarySystem --> BookService
    LibrarySystem --> PatronService
    LibrarySystem --> LendingService
    LibrarySystem --> InventoryService
    LibrarySystem --> ReservationService
    LibrarySystem --> TransferService
    LibrarySystem --> RecommendationService

    BookService ..> Repository
    BookService ..> CopyRepository
    PatronService ..> Repository
    LendingService ..> CopyRepository
    LendingService ..> LoanRepository
    LendingService --> ReservationService
    InventoryService ..> CopyRepository
    InventoryService --> ReservationService
    TransferService ..> CopyRepository
    TransferService --> ReservationService
    ReservationService ..> ReservationRepository
    ReservationService ..> CopyRepository
    RecommendationService --> PatronService
```

### 3. Design patterns (Strategy, Observer, Factory)

```mermaid
classDiagram
    direction LR

    class SearchStrategy {
        <<interface>>
        +matches(book, query) boolean
        +search(books, query) List
    }
    class TitleSearchStrategy
    class AuthorSearchStrategy
    class IsbnSearchStrategy
    class SearchStrategyFactory {
        +forType(SearchType) SearchStrategy$
    }
    SearchStrategy <|.. TitleSearchStrategy
    SearchStrategy <|.. AuthorSearchStrategy
    SearchStrategy <|.. IsbnSearchStrategy
    SearchStrategyFactory ..> SearchStrategy : creates
    BookService ..> SearchStrategy : uses

    class ReservationService {
        <<subject>>
        +addListener(l)
        +removeListener(l)
        +offerCopy(copy)
    }
    class ReservationListener {
        <<interface>>
        +onReservationReady(reservation, patron, book, copy)
    }
    class PatronInboxListener
    class EmailNotificationListener
    ReservationService o-- "*" ReservationListener : notifies
    ReservationListener <|.. PatronInboxListener
    ReservationListener <|.. EmailNotificationListener

    class RecommendationStrategy {
        <<interface>>
        +recommend(patron, limit) List
    }
    class CollaborativeFilteringStrategy
    class ContentBasedStrategy
    class PopularityStrategy
    class RecommendationService {
        -List strategies
        +recommend(patronId, limit) List
    }
    RecommendationStrategy <|.. CollaborativeFilteringStrategy
    RecommendationStrategy <|.. ContentBasedStrategy
    RecommendationStrategy <|.. PopularityStrategy
    RecommendationService o-- "*" RecommendationStrategy : ordered chain
```

---

## Design patterns used

| Pattern | Where | Why |
|---|---|---|
| **Strategy** | `SearchStrategy` (title / author / ISBN) and `RecommendationStrategy` (collaborative / content-based / popularity) | Algorithms are interchangeable without touching the services that use them. |
| **Observer** | `ReservationService` (subject) → `ReservationListener` (`PatronInboxListener`, `EmailNotificationListener`) | Notification channels are added or removed without modifying reservation logic. A failing listener is logged and doesn't stop the rest. |
| **Factory** | `PatronFactory` (by `PatronType`), `SearchStrategyFactory` (by `SearchType`) | Callers don't depend on concrete subclasses. |
| **Builder** | `Book.builder()` | Readable construction of an object with validated, partly optional fields. |
| **Repository** | `Repository<K,T>` + in-memory implementations | Services are decoupled from storage; a database implementation can be dropped in later. |

---

## OOP concepts

* **Encapsulation** – state is private; `BookCopy` owns its status transitions (`markBorrowed()`, `arriveAt()`, …) and throws if a transition is illegal, so no service can put a copy into an inconsistent state.
* **Inheritance & polymorphism** – `Patron` is abstract; `StudentPatron` (3 loans / 14 days), `RegularPatron` (5 / 21) and `PremiumPatron` (10 / 30) override the lending policy. `LendingService` just calls `patron.getMaxActiveLoans()`; it never checks the type.
* **Abstraction** – services depend on interfaces (`Repository`, `SearchStrategy`, `RecommendationStrategy`, `ReservationListener`).

## SOLID

| Principle | How it is applied |
|---|---|
| **S**ingle Responsibility | One service per concern: catalogue (`BookService`), members (`PatronService`), lending, inventory/branches, reservations, transfers, recommendations. Models hold data + their own invariants only. |
| **O**pen/Closed | New search type, recommender, notification channel or patron tier = add a class (and one factory line); existing services are unchanged. |
| **L**iskov Substitution | Any `Patron` subtype, `SearchStrategy`, `RecommendationStrategy` or `ReservationListener` can replace another with no change in caller behaviour. |
| **I**nterface Segregation | Small, focused interfaces (`ReservationListener` has one method; `CopyRepository` adds only the queries copies need). |
| **D**ependency Inversion | Services receive interfaces through constructors. Only `LibrarySystem` knows the concrete classes. `Clock` is injected too, which makes overdue logic testable. |

## Java collections & algorithms

| Collection | Usage |
|---|---|
| `ConcurrentHashMap` | Backing store of every in-memory repository (O(1) lookup by id). |
| `ArrayList` / `List.of` / `toList()` | Patron history, query results (returned unmodifiable). |
| `LinkedHashSet` | Merging recommendation results while keeping order and uniqueness. |
| `HashSet` / `Set` | Preferred genres, "already read" sets, intersection for Jaccard similarity. |
| `EnumMap` | `SearchStrategyFactory` registry. |
| `HashMap` | Genre/author profiles, score tables. |
| `CopyOnWriteArrayList` | Observer list (safe to modify while notifying). |
| `PriorityQueue` | Bounded min-heap in `TopK`: top-*k* recommendations in **O(n log k)** instead of sorting all *n* candidates. |

### Recommendation engine

`RecommendationService` runs an ordered **chain** and fills the result until `limit` distinct books are found:

1. **Collaborative filtering** – Jaccard similarity between the patron's borrowed set and every other patron's; unread books of similar patrons are scored by summed similarity.
2. **Content-based** – genre/author weights are built from history (+ declared `preferredGenres`) and every unread book is scored against the profile.
3. **Popularity** – cold-start fallback: most-borrowed titles the patron hasn't read.

---

## Key behaviours & business rules

* **Copies vs. books** – a `Book` is the title (ISBN); a `BookCopy` is a physical item in a specific branch. Availability is per copy.
* **Lending** – checkout is rejected when the patron is unknown, the copy is unavailable / held for someone else, or the patron has reached their tier limit. Due date = checkout date + tier loan period.
* **Reservations** – only possible when *every* copy is out. FIFO per title. When a copy returns, arrives via transfer or is newly added, it is **held** (`RESERVED`) for the first waiting patron, the reservation becomes `READY` and all listeners are notified. Only that patron can check it out. Cancelling a `READY` reservation passes the copy to the next patron.
* **Transfers** – two steps: `initiateTransfer` (copy → `IN_TRANSIT`) and `completeTransfer` (copy → `AVAILABLE` at destination). Only shelf copies can be transferred.
* **Safe removal** – a book can only be removed when none of its copies are borrowed, held or in transit.
* **Errors** – domain failures throw `LibraryException` subclasses (`EntityNotFoundException`, `DuplicateEntityException`, `BusinessRuleException`) and are logged at `WARNING`.

## Logging

`java.util.logging` configured by `src/main/resources/logging.properties` (console + `logs/library.log`).
`INFO` = successful state changes (book added, checkout, return, transfer, reservation ready, …);
`WARNING` = rejected operations (duplicate, limit reached, unavailable copy, unknown ids);
`SEVERE` = a notification listener threw an exception.
It is a standard-library choice so the project has zero dependencies; because every class uses a plain `Logger`, switching to SLF4J/Logback would only change the logger declaration.

## Testing

`src/test/java/com/library/LibraryTests.java` – 26 tests covering book CRUD & search, patron tiers/updates, checkout/return, limits, overdue detection (injected `Clock`), inventory counts, reservation FIFO / cancel / notification / failing listener, transfers and all three recommendation strategies. Run with `./scripts/test.sh`.

## Assumptions & limitations

* Everything is in memory (explicitly out of scope: persistence, DB, external APIs); the `Repository` interfaces are the seam for adding it.
* Services use coarse `synchronized` methods for the lending/reservation/transfer flows; this is fine for a demo but a real deployment would need transactional storage.
* Fines, renewals and reservation expiry are not modelled.
* E-mail notification is simulated by logging.
