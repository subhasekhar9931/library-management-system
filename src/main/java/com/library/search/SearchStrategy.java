package com.library.search;

import com.library.model.Book;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** Strategy pattern: each implementation decides which attribute of a {@link Book} is matched. */
public interface SearchStrategy {
    boolean matches(Book book, String query);

    default List<Book> search(Collection<Book> books, String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String q = query.trim();
        return books.stream().filter(b -> matches(b, q))
                .sorted(Comparator.comparing(Book::getTitle, String.CASE_INSENSITIVE_ORDER)).toList();
    }
}
