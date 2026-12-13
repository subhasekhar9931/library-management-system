package com.library.recommendation;

import com.library.model.Book;
import com.library.model.Patron;

import java.util.List;

/** Strategy pattern: different algorithms for ranking books a patron has not read yet. */
public interface RecommendationStrategy {
    List<Book> recommend(Patron patron, int limit);
}
