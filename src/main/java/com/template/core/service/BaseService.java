package com.template.core.service;

import com.template.core.entity.BaseEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BaseService<T extends BaseEntity, D> {
    
    T create(D dto);
    
    T update(UUID id, D dto);
    
    Optional<T> findById(UUID id);
    
    List<T> findAll();
    
    Page<T> findAll(Pageable pageable);
    
    void deleteById(UUID id);
    
    void delete(T entity);
    
    boolean existsById(UUID id);
    
    long count();
    
    List<T> saveAll(List<T> entities);
    
    T patch(UUID id, D dto);
}