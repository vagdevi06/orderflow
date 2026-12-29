package com.orderflow.order;

import java.math.BigDecimal;
import java.util.Optional;

public interface ProductCatalog {

    Optional<Product> findById(Long productId);

    record Product(Long id, String name, BigDecimal price) {
    }
}
