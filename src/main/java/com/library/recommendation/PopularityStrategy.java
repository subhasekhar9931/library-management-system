package com.library.recommendation;

import com.library.model.Book;
import com.library.model.LoanRecord;
import com.library.model.Patron;
import com.library.repository.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Cold-start fallback: the most borrowed titles overall that the patron has not borrowed yet. */
public class PopularityStrategy implements RecommendationStrategy {
    private final Repository<String, Patron> patrons;
    private final Repository<String, Book> books;

    public PopularityStrategy(Repository<String, Patron> patrons, Repository<String, Book> books) {
        this.patrons = patrons;
        this.books = books;
    }

    @Override
    public List<Book> recommend(Patron patron, int limit) {
        Set<String> mine = patron.getBorrowingHistory().stream().map(LoanRecord::getIsbn)
                .collect(Collectors.toSet());
        Map<Book, Double> counts = new HashMap<>();
        for (Patron p : patrons.findAll()) {
            for (LoanRecord loan : p.getBorrowingHistory()) {
                if (!mine.contains(loan.getIsbn())) {
                    books.findById(loan.getIsbn()).ifPresent(b -> counts.merge(b, 1.0, Double::sum));
                }
            }
        }
        return TopK.select(counts, limit);
    }
}
