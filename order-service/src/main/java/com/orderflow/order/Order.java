package com.orderflow.order;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String customerEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;

    private String failureReason;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    @BatchSize(size = 50)
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {
    }

    public Order(String customerEmail) {
        this.id = UUID.randomUUID();
        this.customerEmail = customerEmail;
        this.status = OrderStatus.PENDING;
        this.totalAmount = BigDecimal.ZERO;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void addItem(Long productId, String productName, BigDecimal unitPrice, int quantity) {
        items.add(new OrderItem(this, productId, productName, unitPrice, quantity));
        totalAmount = totalAmount.add(unitPrice.multiply(BigDecimal.valueOf(quantity)));
    }

    // Each method returns false when the change no longer applies,
    // so duplicate or late events are ignored safely.

    public boolean markStockReserved() {
        if (status != OrderStatus.PENDING) {
            return false;
        }
        return changeStatus(OrderStatus.STOCK_RESERVED);
    }

    public boolean confirm() {
        if (isFinished()) {
            return false;
        }
        return changeStatus(OrderStatus.CONFIRMED);
    }

    public boolean cancel(String reason) {
        if (isFinished()) {
            return false;
        }
        failureReason = reason;
        return changeStatus(OrderStatus.CANCELLED);
    }

    private boolean isFinished() {
        return status == OrderStatus.CONFIRMED || status == OrderStatus.CANCELLED;
    }

    private boolean changeStatus(OrderStatus newStatus) {
        status = newStatus;
        updatedAt = Instant.now();
        return true;
    }

    public UUID getId() { return id; }
    public String getCustomerEmail() { return customerEmail; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<OrderItem> getItems() { return items; }
}
