package com.trailer.core.repository;

import com.trailer.core.domain.Entity;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public interface Repository<T extends Entity> {
    void save(T e);
    Optional<T> findById(String id);
    List<T> findAll();
    void delete(String id);
}