package com.example.demo.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
public class RootController {

    @GetMapping("/api")
    public Map<String, Object> apiInformation() {
        Map<String, Object> page = new LinkedHashMap<>();
        page.put("name", "Product REST API");
        page.put("description", "An API for managing products.");
        page.put("authentication", Map.of(
                "required", true,
                "httpBasic", "HTTP Basic authentication is supported.",
                "bearerToken", "POST /api/auth/login to obtain a Bearer token."));
        page.put("endpoints", List.of(
                endpoint("POST", "/api/auth/login", "Authenticate and obtain a Bearer token."),
                endpoint("GET", "/api/products", "List all products."),
                endpoint("GET", "/api/products/{id}", "Get a product by ID."),
                endpoint("POST", "/api/products", "Create a product."),
                endpoint("PUT", "/api/products/{id}", "Update a product."),
                endpoint("DELETE", "/api/products/{id}", "Delete a product.")));
        return page;
    }

    private Map<String, String> endpoint(String method, String path, String description) {
        return Map.of("method", method, "path", path, "description", description);
    }
}