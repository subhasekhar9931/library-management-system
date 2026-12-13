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

/**
 * Builds a taste profile (genre and author weights) from the patron's borrowing history and declared genre
 * preferences, then scores every unread book against it. Cost: O(h + n) to score, O(n log k) to pick the top k.
 */
public class ContentBasedStrategy implements RecommendationStrategy {
    static final double GENRE_WEIGHT = 1.0;
    static final double AUTHOR_WEIGHT = 1.5;
    static final double DECLARED_PREFERENCE_BOOST = 2.0;

    private final Repository<String, Book> books;

    public ContentBasedStrategy(Repository<String, Book> books) {
        this.books = books;
    }

    @Override
    public List<Book> recommend(Patron patron, int limit) {
        Map<String, Double> genreProfile = new HashMap<>();
        Map<String, Double> authorProfile = new HashMap<>();
        Set<String> alreadyRead = new HashSet<>();

        for (LoanRecord loan : patron.getBorrowingHistory()) {
            alreadyRead.add(loan.getIsbn());
            books.findById(loan.getIsbn()).ifPresent(b -> {
                genreProfile.merge(b.getGenre().toLowerCase(), GENRE_WEIGHT, Double::sum);
                authorProfile.merge(b.getAuthor().toLowerCase(), AUTHOR_WEIGHT, Double::sum);
            });
        }
        patron.getPreferredGenres()
                .forEach(g -> genreProfile.merge(g.toLowerCase(), DECLARED_PREFERENCE_BOOST, Double::sum));

        Map<Book, Double> scores = new HashMap<>();
        for (Book candidate : books.findAll()) {
            if (alreadyRead.contains(candidate.getIsbn())) {
                continue;
            }
            double score = genreProfile.getOrDefault(candidate.getGenre().toLowerCase(), 0.0)
                    + authorProfile.getOrDefault(candidate.getAuthor().toLowerCase(), 0.0);
            if (score > 0) {
                scores.put(candidate, score);
            }
        }
        return TopK.select(scores, limit);
    }
}
