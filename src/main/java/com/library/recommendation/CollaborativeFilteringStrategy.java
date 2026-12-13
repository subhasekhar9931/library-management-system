package com.library.recommendation;

import com.library.model.Book;
import com.library.model.LoanRecord;
import com.library.model.Patron;
import com.library.repository.Repository;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * User-based collaborative filtering: patrons whose borrowed sets overlap with yours (Jaccard similarity) "vote"
 * for the books you have not read, weighted by how similar they are to you.
 * Cost: O(P * h) over P patrons with average history h, plus O(n log k) for the top-k selection.
 */
public class CollaborativeFilteringStrategy implements RecommendationStrategy {
    private final Repository<String, Patron> patrons;
    private final Repository<String, Book> books;

    public CollaborativeFilteringStrategy(Repository<String, Patron> patrons, Repository<String, Book> books) {
        this.patrons = patrons;
        this.books = books;
    }

    @Override
    public List<Book> recommend(Patron patron, int limit) {
        Set<String> mine = isbnsOf(patron);
        if (mine.isEmpty()) {
            return List.of();
        }
        Map<Book, Double> scores = new HashMap<>();
        for (Patron other : patrons.findAll()) {
            if (other.getPatronId().equals(patron.getPatronId())) {
                continue;
            }
            Set<String> theirs = isbnsOf(other);
            Set<String> common = new HashSet<>(mine);
            common.retainAll(theirs);
            if (common.isEmpty()) {
                continue;
            }
            double similarity = (double) common.size() / (mine.size() + theirs.size() - common.size());
            for (String isbn : theirs) {
                if (!mine.contains(isbn)) {
                    books.findById(isbn).ifPresent(b -> scores.merge(b, similarity, Double::sum));
                }
            }
        }
        return TopK.select(scores, limit);
    }

    private static Set<String> isbnsOf(Patron p) {
        return p.getBorrowingHistory().stream().map(LoanRecord::getIsbn).collect(Collectors.toSet());
    }
}
