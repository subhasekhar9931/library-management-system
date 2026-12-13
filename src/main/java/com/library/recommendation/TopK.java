package com.library.recommendation;

import com.library.model.Book;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Selects the {@code k} highest-scoring books with a bounded min-heap: O(n log k) time, O(k) extra space,
 * instead of sorting all n candidates (O(n log n)). Ties are broken by title for deterministic output.
 */
final class TopK {
    private static final Comparator<Map.Entry<Book, Double>> BY_SCORE_THEN_TITLE =
            Map.Entry.<Book, Double>comparingByValue()
                    .thenComparing(e -> e.getKey().getTitle(), Comparator.reverseOrder());

    private TopK() {
    }

    static List<Book> select(Map<Book, Double> scores, int k) {
        if (k <= 0) {
            return List.of();
        }
        PriorityQueue<Map.Entry<Book, Double>> heap = new PriorityQueue<>(k + 1, BY_SCORE_THEN_TITLE);
        for (Map.Entry<Book, Double> entry : scores.entrySet()) {
            heap.offer(entry);
            if (heap.size() > k) {
                heap.poll(); // drop the current weakest
            }
        }
        List<Book> result = new ArrayList<>(heap.size());
        while (!heap.isEmpty()) {
            result.add(heap.poll().getKey());
        }
        Collections.reverse(result); // best first
        return result;
    }
}
