package com.template.core.service;

import com.template.core.entity.BaseEntity;
import com.template.core.exception.ResourceNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
public abstract class AbstractBaseService<T extends BaseEntity, D, R extends JpaRepository<T, UUID>> 
        implements BaseService<T, D> {
    
    protected final R repository;
    protected final Class<T> entityClass;
    
    protected AbstractBaseService(R repository, Class<T> entityClass) {
        this.repository = repository;
        this.entityClass = entityClass;
    }
    
    protected abstract T mapToEntity(D dto);
    
    protected abstract T updateEntity(T entity, D dto);
    
    @Override
    @Transactional
    public T create(D dto) {
        T entity = mapToEntity(dto);
        T saved = repository.save(entity);
        log.debug("Created {} with id: {}", entityClass.getSimpleName(), saved.getId());
        return saved;
    }
    
    @Override
    @Transactional
    public T update(UUID id, D dto) {
        T entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(entityClass.getSimpleName(), "id", id));
        
        T updated = updateEntity(entity, dto);
        T saved = repository.save(updated);
        log.debug("Updated {} with id: {}", entityClass.getSimpleName(), id);
        return saved;
    }
    
    @Override
    @Transactional(readOnly = true)
    public Optional<T> findById(UUID id) {
        return repository.findById(id);
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<T> findAll() {
        return repository.findAll();
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<T> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }
    
    @Override
    @Transactional
    public void deleteById(UUID id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException(entityClass.getSimpleName(), "id", id);
        }
        repository.deleteById(id);
        log.debug("Deleted {} with id: {}", entityClass.getSimpleName(), id);
    }
    
    @Override
    @Transactional
    public void delete(T entity) {
        repository.delete(entity);
        log.debug("Deleted {} with id: {}", entityClass.getSimpleName(), entity.getId());
    }
    
    @Override
    @Transactional(readOnly = true)
    public boolean existsById(UUID id) {
        return repository.existsById(id);
    }
    
    @Override
    @Transactional(readOnly = true)
    public long count() {
        return repository.count();
    }
    
    @Override
    @Transactional
    public List<T> saveAll(List<T> entities) {
        List<T> saved = repository.saveAll(entities);
        log.debug("Saved {} {} entities", saved.size(), entityClass.getSimpleName());
        return saved;
    }
    
    @Override
    @Transactional
    public T patch(UUID id, D dto) {
        // Default implementation same as update
        // Override in specific services for partial updates
        return update(id, dto);
    }
}