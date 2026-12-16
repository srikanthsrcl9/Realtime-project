package com.example.shop.controller;

import com.example.shop.dto.ApiDtos.*;
import com.example.shop.service.CatalogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Profile("backend")
public class ProductController {
    private final CatalogService catalog;

    @GetMapping
    public List<ProductResponse> products(@RequestParam(required = false) String q,
                                          @RequestParam(required = false) Long categoryId) {
        return catalog.products(q, categoryId);
    }

    @GetMapping("/{id}")
    public ProductResponse product(@PathVariable Long id) { return catalog.product(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ProductResponse create(@Valid @RequestBody ProductRequest request) { return catalog.createProduct(request); }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return catalog.updateProduct(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) { catalog.deleteProduct(id); }
}
