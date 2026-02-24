package com.enterprise.api.health;

import com.enterprise.api.service.ProductService;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Custom health indicator for the Products service.
 *
 * Exposes at: GET /actuator/health
 * Used by:
 *   - Kubernetes liveness probe
 *   - Kubernetes readiness probe
 *   - Pipeline smoke test after deployment
 */
@Component
public class ProductServiceHealthIndicator implements HealthIndicator {

    private final ProductService productService;

    public ProductServiceHealthIndicator(ProductService productService) {
        this.productService = productService;
    }

    @Override
    public Health health() {
        try {
            long count = productService.count();
            return Health.up()
                    .withDetail("productCount", count)
                    .withDetail("status", "Product service operational")
                    .build();
        } catch (Exception e) {
            return Health.down()
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}
