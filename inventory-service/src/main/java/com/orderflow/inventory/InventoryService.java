package com.orderflow.inventory;

import com.orderflow.inventory.outbox.Outbox;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

    private final ProductRepository products;
    private final ReservationRepository reservations;
    private final Outbox outbox;

    public InventoryService(ProductRepository products, ReservationRepository reservations, Outbox outbox) {
        this.products = products;
        this.reservations = reservations;
        this.outbox = outbox;
    }

    @Transactional
    public void reserve(Events.OrderCreated event) {
        UUID orderId = event.orderId();
        if (reservations.existsById(orderId)) {
            log.info("Order {} was already handled, skipping", orderId);
            return;
        }
        List<Reservation.Item> items = event.items().stream()
                .map(i -> new Reservation.Item(i.productId(), i.quantity()))
                .toList();
        Map<Long, Product> locked = lockProducts(items);

        // Check everything first: an order gets all of its items or none.
        for (Reservation.Item item : items) {
            Product product = locked.get(item.productId());
            if (product == null || product.getAvailable() < item.quantity()) {
                String reason = product == null
                        ? "Unknown product: " + item.productId()
                        : "Not enough stock: product %d has %d left".formatted(product.getId(), product.getAvailable());
                reservations.save(new Reservation(orderId, Reservation.Status.REJECTED, List.of()));
                outbox.add(MessagingConfig.STOCK_REJECTED, orderId.toString(),
                        new Events.StockRejected(orderId, reason));
                log.info("Rejected order {}: {}", orderId, reason);
                return;
            }
        }

        items.forEach(i -> locked.get(i.productId()).take(i.quantity()));
        reservations.save(new Reservation(orderId, Reservation.Status.RESERVED, items));
        outbox.add(MessagingConfig.STOCK_RESERVED, orderId.toString(),
                new Events.StockReserved(orderId, event.totalAmount()));
        log.info("Reserved stock for order {}", orderId);
    }

    @Transactional
    public void release(UUID orderId) {
        Reservation reservation = reservations.findById(orderId).orElse(null);
        if (reservation == null || reservation.getStatus() != Reservation.Status.RESERVED) {
            log.info("Nothing to release for order {}", orderId);
            return;
        }
        Map<Long, Product> locked = lockProducts(reservation.getItems());
        reservation.getItems().forEach(i -> locked.get(i.productId()).putBack(i.quantity()));
        reservation.release();
        log.info("Released stock for order {}", orderId);
    }

    private Map<Long, Product> lockProducts(List<Reservation.Item> items) {
        List<Long> ids = items.stream().map(Reservation.Item::productId).toList();
        return products.lockAllById(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
    }
}
