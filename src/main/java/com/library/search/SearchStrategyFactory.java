package com.library.search;

import java.util.EnumMap;
import java.util.Map;

/** Factory pattern: maps a {@link SearchType} to its strategy. New strategies only need registering here. */
public final class SearchStrategyFactory {
    private static final Map<SearchType, SearchStrategy> STRATEGIES = new EnumMap<>(SearchType.class);

    static {
        STRATEGIES.put(SearchType.TITLE, new TitleSearchStrategy());
        STRATEGIES.put(SearchType.AUTHOR, new AuthorSearchStrategy());
        STRATEGIES.put(SearchType.ISBN, new IsbnSearchStrategy());
    }

    private SearchStrategyFactory() {
    }

    public static SearchStrategy forType(SearchType type) {
        return STRATEGIES.get(type);
    }
}
