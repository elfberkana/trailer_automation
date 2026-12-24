package com.trailer.core.repository;

public class InMemoryRepository<T extends Entity> implements Repository<T> {
    private final Map<String, T> store = new ConcurrentHashMap<>();
    @Override public void save(T e) { store.put(e.getId(), e); }
    @Override public Optional<T> findById(String id) { return Optional.ofNullable(store.get(id)); }
    @Override public List<T> findAll() { return new ArrayList<>(store.values()); }
    @Override public void delete(String id) { store.remove(id); }
}