package com.enterprise.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Enterprise DevSecOps Pipeline — Spring Boot Demo Application
 *
 * This application exists to demonstrate a production-grade CI/CD pipeline.
 * It exposes a simple Products API with full security, observability, and
 * health check instrumentation so the pipeline has something real to build,
 * test, scan, and deploy.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
