package com.library.service;

import com.library.model.Book;
import com.library.model.Patron;
import com.library.recommendation.RecommendationStrategy;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Runs an ordered chain of {@link RecommendationStrategy} implementations and merges their results until
 * {@code limit} distinct books are found (e.g. collaborative first, then content-based, then popularity).
 */
public class RecommendationService {
    private static final Logger LOG = Logger.getLogger(RecommendationService.class.getName());

    private final PatronService patronService;
    private final List<RecommendationStrategy> strategies;

    public RecommendationService(PatronService patronService, List<RecommendationStrategy> strategies) {
        this.patronService = patronService;
        this.strategies = List.copyOf(strategies);
    }

    public List<Book> recommend(String patronId, int limit) {
        Patron patron = patronService.getPatron(patronId);
        Set<Book> result = new LinkedHashSet<>();
        for (RecommendationStrategy strategy : strategies) {
            if (result.size() >= limit) {
                break;
            }
            result.addAll(strategy.recommend(patron, limit));
        }
        List<Book> top = result.stream().limit(limit).toList();
        LOG.info(() -> "Generated " + top.size() + " recommendation(s) for " + patron);
        return top;
    }

    public List<Book> recommend(String patronId, int limit, RecommendationStrategy strategy) {
        return strategy.recommend(patronService.getPatron(patronId), limit);
    }
}
