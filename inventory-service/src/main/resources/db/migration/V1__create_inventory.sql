CREATE TABLE products (
    id        BIGINT PRIMARY KEY,
    name      VARCHAR(255)   NOT NULL,
    price     NUMERIC(12, 2) NOT NULL CHECK (price >= 0),
    available INTEGER        NOT NULL CHECK (available >= 0)
);

CREATE TABLE reservations (
    order_id   UUID PRIMARY KEY,
    status     VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE reservation_items (
    order_id   UUID    NOT NULL REFERENCES reservations (order_id) ON DELETE CASCADE,
    product_id BIGINT  NOT NULL REFERENCES products (id),
    quantity   INTEGER NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (order_id, product_id)
);

INSERT INTO products (id, name, price, available) VALUES
    (1, 'Mechanical Keyboard', 89.99, 50),
    (2, 'Wireless Mouse', 39.99, 100),
    (3, '27-inch Monitor', 279.00, 20),
    (4, 'USB-C Hub', 49.50, 75),
    (5, 'Laptop Stand', 34.95, 60),
    (6, 'Limited Edition Headphones', 199.00, 2);
