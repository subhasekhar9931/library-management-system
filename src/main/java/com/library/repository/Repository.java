package com.library.repository;

import java.util.List;
import java.util.Optional;

/** Generic storage abstraction. Services depend on this, never on a concrete store (DIP). */
public interface Repository<K, T> {
    void save(T entity);

    Optional<T> findById(K id);

    List<T> findAll();

    boolean delete(K id);

    boolean exists(K id);
}
