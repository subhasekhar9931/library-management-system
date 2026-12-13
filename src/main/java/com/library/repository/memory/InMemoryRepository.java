package com.library.repository.memory;

import com.library.repository.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/** Map-backed {@link Repository}; the assignment explicitly excludes real persistence. */
public class InMemoryRepository<K, T> implements Repository<K, T> {
    private final Map<K, T> store = new ConcurrentHashMap<>();
    private final Function<T, K> idExtractor;

    public InMemoryRepository(Function<T, K> idExtractor) {
        this.idExtractor = idExtractor;
    }

    @Override
    public void save(T entity) {
        store.put(idExtractor.apply(entity), entity);
    }

    @Override
    public Optional<T> findById(K id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public boolean delete(K id) {
        return store.remove(id) != null;
    }

    @Override
    public boolean exists(K id) {
        return store.containsKey(id);
    }
}
