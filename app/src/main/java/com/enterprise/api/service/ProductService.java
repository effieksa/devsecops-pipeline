package com.enterprise.api.service;

import com.enterprise.api.model.Product;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Product service — business logic layer.
 *
 * Demonstrates:
 * - Structured logging with contextual fields (no sensitive data logged)
 * - Prometheus metrics instrumentation via Micrometer
 * - In-memory store (replace with JPA repository in production)
 */
@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    // In-memory store — replace with @Repository + JPA in production
    private final Map<String, Product> store = new ConcurrentHashMap<>();

    // Prometheus metrics
    private final Counter productsCreated;
    private final Counter productsDeleted;
    private final Timer findAllTimer;

    public ProductService(MeterRegistry registry) {
        this.productsCreated = Counter.builder("products.created.total")
                .description("Total number of products created")
                .register(registry);

        this.productsDeleted = Counter.builder("products.deleted.total")
                .description("Total number of products deleted")
                .register(registry);

        this.findAllTimer = Timer.builder("products.findall.duration")
                .description("Time taken to retrieve all products")
                .register(registry);

        // Seed some demo data
        seedData();
    }

    public List<Product> findAll() {
        return findAllTimer.record(() -> {
            log.debug("Retrieving all products, count={}", store.size());
            return new ArrayList<>(store.values());
        });
    }

    public Optional<Product> findById(String id) {
        log.debug("Looking up product id={}", id);
        return Optional.ofNullable(store.get(id));
    }

    public Product create(Product product) {
        store.put(product.getId(), product);
        productsCreated.increment();
        // Structured log — never log PII or sensitive fields
        log.info("Product created id={} category={}", product.getId(), product.getCategory());
        return product;
    }

    public Optional<Product> update(String id, Product updated) {
        if (!store.containsKey(id)) {
            return Optional.empty();
        }
        updated.setId(id);
        updated.setUpdatedAt(Instant.now());
        store.put(id, updated);
        log.info("Product updated id={}", id);
        return Optional.of(updated);
    }

    public boolean delete(String id) {
        boolean removed = store.remove(id) != null;
        if (removed) {
            productsDeleted.increment();
            log.info("Product deleted id={}", id);
        }
        return removed;
    }

    public long count() {
        return store.size();
    }

    private void seedData() {
        create(new Product("Widget Pro", "Industrial-grade widget", new BigDecimal("49.99"), "hardware"));
        create(new Product("Cloud Monitor", "Real-time cloud monitoring tool", new BigDecimal("199.00"), "software"));
        create(new Product("SecureVault Key", "Hardware security key FIDO2", new BigDecimal("89.95"), "security"));
    }
}
