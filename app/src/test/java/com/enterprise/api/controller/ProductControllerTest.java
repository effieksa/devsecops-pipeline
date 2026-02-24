package com.enterprise.api.controller;

import com.enterprise.api.model.Product;
import com.enterprise.api.service.ProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
@DisplayName("ProductController Tests")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    private Product testProduct;

    @BeforeEach
    void setUp() {
        testProduct = new Product("Test Widget", "A test product", new BigDecimal("29.99"), "hardware");
    }

    // ─── GET /api/v1/products ─────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/v1/products")
    class GetAllProducts {

        @Test
        @DisplayName("Should return 200 with list of products")
        void shouldReturnAllProducts() throws Exception {
            when(productService.findAll()).thenReturn(List.of(testProduct));

            mockMvc.perform(get("/api/v1/products")
                    .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Test Widget")))
                .andExpect(jsonPath("$[0].category", is("hardware")));

            verify(productService, times(1)).findAll();
        }

        @Test
        @DisplayName("Should return 200 with empty list when no products exist")
        void shouldReturnEmptyList() throws Exception {
            when(productService.findAll()).thenReturn(List.of());

            mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        }
    }

    // ─── GET /api/v1/products/{id} ────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/v1/products/{id}")
    class GetProductById {

        @Test
        @DisplayName("Should return 200 with product when found")
        void shouldReturnProductWhenFound() throws Exception {
            when(productService.findById(testProduct.getId()))
                    .thenReturn(Optional.of(testProduct));

            mockMvc.perform(get("/api/v1/products/{id}", testProduct.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(testProduct.getId())))
                .andExpect(jsonPath("$.name", is("Test Widget")))
                .andExpect(jsonPath("$.price", is(29.99)));
        }

        @Test
        @DisplayName("Should return 404 when product not found")
        void shouldReturn404WhenNotFound() throws Exception {
            when(productService.findById("nonexistent-id"))
                    .thenReturn(Optional.empty());

            mockMvc.perform(get("/api/v1/products/{id}", "nonexistent-id"))
                .andExpect(status().isNotFound());
        }
    }

    // ─── POST /api/v1/products ────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/v1/products")
    class CreateProduct {

        @Test
        @DisplayName("Should return 201 with created product")
        void shouldCreateProduct() throws Exception {
            when(productService.create(any(Product.class))).thenReturn(testProduct);

            mockMvc.perform(post("/api/v1/products")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(testProduct)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("Test Widget")))
                .andExpect(jsonPath("$.id", notNullValue()));
        }

        @Test
        @DisplayName("Should return 400 when name is blank — input validation")
        void shouldReturn400WhenNameBlank() throws Exception {
            Product invalid = new Product("", "desc", new BigDecimal("10.00"), "hardware");

            mockMvc.perform(post("/api/v1/products")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());

            verify(productService, never()).create(any());
        }

        @Test
        @DisplayName("Should return 400 when price is negative — input validation")
        void shouldReturn400WhenPriceNegative() throws Exception {
            Product invalid = new Product("Valid Name", "desc", new BigDecimal("-5.00"), "hardware");

            mockMvc.perform(post("/api/v1/products")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());

            verify(productService, never()).create(any());
        }
    }

    // ─── DELETE /api/v1/products/{id} ─────────────────────────────────────────

    @Nested
    @DisplayName("DELETE /api/v1/products/{id}")
    class DeleteProduct {

        @Test
        @DisplayName("Should return 204 when product deleted")
        void shouldDeleteProduct() throws Exception {
            when(productService.delete(testProduct.getId())).thenReturn(true);

            mockMvc.perform(delete("/api/v1/products/{id}", testProduct.getId()))
                .andExpect(status().isNoContent());
        }

        @Test
        @DisplayName("Should return 404 when product not found for deletion")
        void shouldReturn404WhenNotFound() throws Exception {
            when(productService.delete("nonexistent")).thenReturn(false);

            mockMvc.perform(delete("/api/v1/products/{id}", "nonexistent"))
                .andExpect(status().isNotFound());
        }
    }

    // ─── Security Header Tests ────────────────────────────────────────────────

    @Nested
    @DisplayName("Security Headers")
    class SecurityHeaders {

        @Test
        @DisplayName("Should include security headers on all responses")
        void shouldIncludeSecurityHeaders() throws Exception {
            when(productService.findAll()).thenReturn(List.of());

            mockMvc.perform(get("/api/v1/products"))
                .andExpect(header().exists("X-Content-Type-Options"))
                .andExpect(header().exists("X-Frame-Options"))
                .andExpect(header().string("X-Frame-Options", "DENY"));
        }
    }
}
