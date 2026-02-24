package com.enterprise.api.service;

import com.enterprise.api.model.Product;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ProductService Tests")
class ProductServiceTest {

    private ProductService productService;

    @BeforeEach
    void setUp() {
        // Use SimpleMeterRegistry for unit tests — no Prometheus server needed
        productService = new ProductService(new SimpleMeterRegistry());
    }

    @Test
    @DisplayName("Should seed initial data on startup")
    void shouldSeedInitialData() {
        assertThat(productService.count()).isGreaterThan(0);
    }

    @Test
    @DisplayName("Should create and retrieve product by ID")
    void shouldCreateAndRetrieveProduct() {
        Product product = new Product("Test Item", "Description", new BigDecimal("19.99"), "test");
        Product created = productService.create(product);

        assertThat(created.getId()).isNotNull();

        Optional<Product> found = productService.findById(created.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Test Item");
    }

    @Test
    @DisplayName("Should return empty Optional for non-existent ID")
    void shouldReturnEmptyForNonExistentId() {
        Optional<Product> result = productService.findById("does-not-exist");
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should update product fields")
    void shouldUpdateProduct() {
        Product original = productService.create(
            new Product("Original", "Desc", new BigDecimal("10.00"), "cat"));

        Product updated = new Product("Updated Name", "New Desc", new BigDecimal("20.00"), "cat");
        Optional<Product> result = productService.update(original.getId(), updated);

        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo("Updated Name");
        assertThat(result.get().getId()).isEqualTo(original.getId());
    }

    @Test
    @DisplayName("Should return empty Optional when updating non-existent product")
    void shouldReturnEmptyWhenUpdatingNonExistent() {
        Product product = new Product("Name", "Desc", new BigDecimal("10.00"), "cat");
        Optional<Product> result = productService.update("nonexistent", product);
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should delete existing product")
    void shouldDeleteProduct() {
        Product product = productService.create(
            new Product("To Delete", "Desc", new BigDecimal("5.00"), "cat"));

        boolean deleted = productService.delete(product.getId());
        assertThat(deleted).isTrue();
        assertThat(productService.findById(product.getId())).isEmpty();
    }

    @Test
    @DisplayName("Should return false when deleting non-existent product")
    void shouldReturnFalseWhenDeletingNonExistent() {
        boolean result = productService.delete("nonexistent-id");
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("findAll should return all products")
    void shouldReturnAllProducts() {
        long before = productService.count();
        productService.create(new Product("New Product", "Desc", new BigDecimal("1.00"), "cat"));

        List<Product> all = productService.findAll();
        assertThat(all).hasSize((int) before + 1);
    }
}
