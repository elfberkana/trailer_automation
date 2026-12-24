package com.trailer.core.repository;

import com.trailer.core.domain.Entity;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Optional;

public interface Repository<T extends Entity> {
    void save(T e);
    Optional<T> findById(String id);
    List<T> findAll();
    void delete(String id);
}