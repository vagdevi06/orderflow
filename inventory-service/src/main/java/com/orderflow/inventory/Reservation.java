package com.orderflow.inventory;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "reservations")
public class Reservation {

    public enum Status { RESERVED, REJECTED, RELEASED }

    @Embeddable
    public record Item(
            @Column(name = "product_id", nullable = false) Long productId,
            @Column(name = "quantity", nullable = false) int quantity) {
    }

    @Id
    private UUID orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @ElementCollection
    @CollectionTable(name = "reservation_items", joinColumns = @JoinColumn(name = "order_id"))
    private List<Item> items = new ArrayList<>();

    protected Reservation() {
    }

    Reservation(UUID orderId, Status status, List<Item> items) {
        this.orderId = orderId;
        this.status = status;
        this.items = new ArrayList<>(items);
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    void release() {
        status = Status.RELEASED;
        updatedAt = Instant.now();
    }

    public Status getStatus() { return status; }
    public List<Item> getItems() { return items; }
}
