package com.library.service;

import com.library.exception.BusinessRuleException;
import com.library.exception.DuplicateEntityException;
import com.library.exception.EntityNotFoundException;
import com.library.model.Book;
import com.library.model.BookCopy;
import com.library.repository.CopyRepository;
import com.library.repository.Repository;
import com.library.search.SearchStrategy;
import com.library.search.SearchStrategyFactory;
import com.library.search.SearchType;
import com.library.util.Validation;

import java.util.Comparator;
import java.util.List;
import java.util.logging.Logger;

/** Catalogue management: add / remove / update / search books. */
public class BookService {
    private static final Logger LOG = Logger.getLogger(BookService.class.getName());

    private final Repository<String, Book> books;
    private final CopyRepository copies;

    public BookService(Repository<String, Book> books, CopyRepository copies) {
        this.books = books;
        this.copies = copies;
    }

    public Book addBook(Book book) {
        if (books.exists(book.getIsbn())) {
            LOG.warning("Rejected duplicate book ISBN " + book.getIsbn());
            throw new DuplicateEntityException("Book", book.getIsbn());
        }
        books.save(book);
        LOG.info(() -> "Book added: " + book);
        return book;
    }

    /** Removes the title and all its copies, but only if every copy is on a shelf (nothing out, held or moving). */
    public void removeBook(String isbn) {
        Book book = getBook(isbn);
        List<BookCopy> bookCopies = copies.findByIsbn(book.getIsbn());
        boolean inUse = bookCopies.stream().anyMatch(c -> !c.isAvailable());
        if (inUse) {
            LOG.warning("Cannot remove " + isbn + ": copies are borrowed, held or in transit");
            throw new BusinessRuleException("Cannot remove \"" + book.getTitle()
                    + "\": some copies are borrowed, held or in transit");
        }
        bookCopies.forEach(c -> copies.delete(c.getCopyId()));
        books.delete(book.getIsbn());
        LOG.info(() -> "Book removed: " + book + " (" + bookCopies.size() + " copies)");
    }

    /** Partial update: {@code null} arguments leave the field unchanged. The ISBN is the identity and cannot change. */
    public Book updateBook(String isbn, String title, String author, Integer year, String genre) {
        Book book = getBook(isbn);
        if (title != null) {
            book.setTitle(title);
        }
        if (author != null) {
            book.setAuthor(author);
        }
        if (year != null) {
            book.setPublicationYear(year);
        }
        if (genre != null) {
            book.setGenre(genre);
        }
        books.save(book);
        LOG.info(() -> "Book updated: " + book);
        return book;
    }

    public Book getBook(String isbn) {
        String normalized = Validation.normalizeIsbn(isbn);
        return books.findById(normalized).orElseThrow(() -> {
            LOG.warning("Book not found: " + normalized);
            return new EntityNotFoundException("Book", normalized);
        });
    }

    public List<Book> getAllBooks() {
        return books.findAll().stream()
                .sorted(Comparator.comparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    public List<Book> search(SearchType type, String query) {
        return search(SearchStrategyFactory.forType(type), query);
    }

    public List<Book> search(SearchStrategy strategy, String query) {
        List<Book> result = strategy.search(books.findAll(), query);
        LOG.fine(() -> "Search '" + query + "' with " + strategy.getClass().getSimpleName()
                + " -> " + result.size() + " result(s)");
        return result;
    }
}
