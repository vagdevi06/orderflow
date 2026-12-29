package com.orderflow.inventory;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "products")
public class Product {

    @Id
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int available;

    protected Product() {
    }

    void take(int quantity) {
        if (quantity > available) {
            throw new IllegalStateException("Not enough stock for product " + id);
        }
        available -= quantity;
    }

    void putBack(int quantity) { available += quantity; }

    public Long getId() { return id; }
    public String getName() { return name; }
    public BigDecimal getPrice() { return price; }
    public int getAvailable() { return available; }
}
