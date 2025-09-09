package com.template.core.controller;

import com.template.core.dto.BaseResponse;
import com.template.core.dto.PageResponse;
import com.template.core.entity.BaseEntity;
import com.template.core.service.BaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
public abstract class BaseController<T extends BaseEntity, D> {
    
    protected final BaseService<T, D> service;
    
    @PostMapping
    @Operation(summary = "Create a new resource")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Resource created successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid input"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<T>> create(@Valid @RequestBody D dto) {
        T created = service.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponse.success(created, "Resource created successfully"));
    }
    
    @GetMapping("/{id}")
    @Operation(summary = "Get resource by ID")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Resource found"),
        @ApiResponse(responseCode = "404", description = "Resource not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<T>> getById(
            @Parameter(description = "Resource ID") @PathVariable UUID id) {
        return service.findById(id)
                .map(entity -> ResponseEntity.ok(BaseResponse.success(entity)))
                .orElse(ResponseEntity.notFound().build());
    }
    
    @GetMapping
    @Operation(summary = "Get all resources with pagination")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Resources retrieved successfully"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<PageResponse<T>>> getAll(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<T> page = service.findAll(pageable);
        PageResponse<T> pageResponse = PageResponse.of(page);
        return ResponseEntity.ok(BaseResponse.success(pageResponse));
    }
    
    @PutMapping("/{id}")
    @Operation(summary = "Update resource by ID")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Resource updated successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid input"),
        @ApiResponse(responseCode = "404", description = "Resource not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<T>> update(
            @Parameter(description = "Resource ID") @PathVariable UUID id,
            @Valid @RequestBody D dto) {
        T updated = service.update(id, dto);
        return ResponseEntity.ok(BaseResponse.success(updated, "Resource updated successfully"));
    }
    
    @PatchMapping("/{id}")
    @Operation(summary = "Partially update resource by ID")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Resource patched successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid input"),
        @ApiResponse(responseCode = "404", description = "Resource not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<T>> patch(
            @Parameter(description = "Resource ID") @PathVariable UUID id,
            @RequestBody D dto) {
        T patched = service.patch(id, dto);
        return ResponseEntity.ok(BaseResponse.success(patched, "Resource patched successfully"));
    }
    
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete resource by ID")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Resource deleted successfully"),
        @ApiResponse(responseCode = "404", description = "Resource not found"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<Void> delete(
            @Parameter(description = "Resource ID") @PathVariable UUID id) {
        service.deleteById(id);
        return ResponseEntity.noContent().build();
    }
    
    @GetMapping("/count")
    @Operation(summary = "Get total count of resources")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Count retrieved successfully"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<Long>> count() {
        long count = service.count();
        return ResponseEntity.ok(BaseResponse.success(count));
    }
    
    @GetMapping("/exists/{id}")
    @Operation(summary = "Check if resource exists")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Existence check completed"),
        @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<BaseResponse<Boolean>> exists(
            @Parameter(description = "Resource ID") @PathVariable UUID id) {
        boolean exists = service.existsById(id);
        return ResponseEntity.ok(BaseResponse.success(exists));
    }
}