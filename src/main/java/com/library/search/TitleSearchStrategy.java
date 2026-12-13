package com.library.search;

import com.library.model.Book;

/** Case-insensitive "contains" match on title. */
public class TitleSearchStrategy implements SearchStrategy {
    @Override
    public boolean matches(Book book, String query) {
        return book.getTitle().toLowerCase().contains(query.toLowerCase());
    }
}
