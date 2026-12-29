package com.orderflow.order;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

// Temporary: replaced by a call to the inventory service in Phase 4.
@Component
public class InMemoryProductCatalog implements ProductCatalog {

    private final Map<Long, Product> products = Map.of(
            1L, new Product(1L, "Mechanical Keyboard", new BigDecimal("89.99")),
            2L, new Product(2L, "Wireless Mouse", new BigDecimal("39.99")));

    @Override
    public Optional<Product> findById(Long productId) {
        return Optional.ofNullable(products.get(productId));
    }
}
