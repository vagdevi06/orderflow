package com.orderflow.inventory;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    public record ProductWithStock(Long id, String name, BigDecimal price, int available) {
    }

    public record ProductInfo(Long id, String name, BigDecimal price) implements Serializable {
    }

    private final ProductRepository products;

    public ProductController(ProductRepository products) {
        this.products = products;
    }

    // Not cached: stock changes with every order.
    @GetMapping
    public List<ProductWithStock> all() {
        return products.findAllByOrderById().stream()
                .map(p -> new ProductWithStock(p.getId(), p.getName(), p.getPrice(), p.getAvailable()))
                .toList();
    }

    // Cached in Redis: names and prices rarely change.
    @GetMapping("/{id}")
    @Cacheable("products")
    public ProductInfo one(@PathVariable Long id) {
        return products.findById(id)
                .map(p -> new ProductInfo(p.getId(), p.getName(), p.getPrice()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + id));
    }
}
