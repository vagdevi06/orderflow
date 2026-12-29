package com.orderflow.order;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {

    private final OrderRepository orders;
    private final ProductCatalog catalog;

    public OrderService(OrderRepository orders, ProductCatalog catalog) {
        this.orders = orders;
        this.catalog = catalog;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        // If the same product is listed twice, combine the quantities.
        Map<Long, Integer> quantities = new TreeMap<>();
        request.items().forEach(i -> quantities.merge(i.productId(), i.quantity(), Integer::sum));

        Order order = new Order(request.customerEmail());
        quantities.forEach((productId, quantity) -> {
            // The price always comes from the catalog, never from the client.
            ProductCatalog.Product product = catalog.findById(productId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "Unknown product: " + productId));
            order.addItem(product.id(), product.name(), product.price(), quantity);
        });
        orders.save(order);
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(UUID id) {
        return orders.findById(id)
                .map(OrderResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> recent() {
        return orders.findTop50ByOrderByCreatedAtDesc().stream()
                .map(OrderResponse::from)
                .toList();
    }
}
