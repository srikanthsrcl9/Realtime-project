package com.example.shop.service;

import com.example.shop.dto.ApiDtos.*;
import com.example.shop.exception.ResourceNotFoundException;
import com.example.shop.model.*;
import com.example.shop.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CatalogService {
    private final ProductRepository products;
    private final CategoryRepository categories;

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "products", key = "#p0 + ':' + #p1")
    public List<ProductResponse> products(String query, Long categoryId) {
        List<Product> list = query != null && !query.isBlank()
                ? products.findByNameContainingIgnoreCase(query.trim())
                : categoryId != null ? products.findByCategoryId(categoryId) : products.findAll();
        if (query != null && !query.isBlank() && categoryId != null) {
            list = list.stream().filter(p -> p.getCategory().getId().equals(categoryId)).toList();
        }
        return list.stream().map(this::productDto).toList();
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "product", key = "#p0")
    public ProductResponse product(Long id) { return productDto(productById(id)); }

    @Transactional
    @CacheEvict(cacheNames = {"products", "product", "categories"}, allEntries = true)
    public ProductResponse createProduct(ProductRequest request) {
        Product product = new Product();
        applyProduct(product, request);
        return productDto(products.save(product));
    }

    @Transactional
    @CacheEvict(cacheNames = {"products", "product", "categories"}, allEntries = true)
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = productById(id);
        applyProduct(product, request);
        return productDto(product);
    }

    @Transactional
    @CacheEvict(cacheNames = {"products", "product", "categories"}, allEntries = true)
    public void deleteProduct(Long id) { products.delete(productById(id)); }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "categories")
    public List<CategoryResponse> categories() { return categories.findAll().stream().map(this::categoryDto).toList(); }

    @Transactional
    @CacheEvict(cacheNames = {"products", "product", "categories"}, allEntries = true)
    public CategoryResponse createCategory(CategoryRequest request) {
        if (categories.existsByNameIgnoreCase(request.name().trim()))
            throw new IllegalArgumentException("Category name already exists");
        Category category = new Category();
        category.setName(request.name().trim());
        category.setDescription(request.description());
        return categoryDto(categories.save(category));
    }

    @Transactional
    @CacheEvict(cacheNames = {"products", "product", "categories"}, allEntries = true)
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        Category category = categories.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        if (categories.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id))
            throw new IllegalArgumentException("Category name already exists");
        category.setName(request.name().trim());
        category.setDescription(request.description());
        return categoryDto(category);
    }

    @Transactional
    @CacheEvict(cacheNames = {"products", "product", "categories"}, allEntries = true)
    public void deleteCategory(Long id) {
        Category category = categories.findById(id).orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        categories.delete(category);
    }

    private void applyProduct(Product product, ProductRequest request) {
        Category category = categories.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setStock(request.stock());
        product.setImageUrl(request.imageUrl());
        product.setCategory(category);
    }

    private Product productById(Long id) {
        return products.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    private ProductResponse productDto(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getPrice(), p.getStock(),
                p.getImageUrl(), p.getCategory().getId(), p.getCategory().getName());
    }

    private CategoryResponse categoryDto(Category c) { return new CategoryResponse(c.getId(), c.getName(), c.getDescription()); }
}
