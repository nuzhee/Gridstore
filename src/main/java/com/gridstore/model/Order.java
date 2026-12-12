package com.gridstore.model;

import java.time.OffsetDateTime;
import java.util.List;

public final class Order {
    private final int id;
    private final OffsetDateTime createdAt;
    private final List<OrderItem> items;

    public Order(int id, OffsetDateTime createdAt, List<OrderItem> items) {
        this.id = id;
        this.createdAt = createdAt;
        this.items = List.copyOf(items);
    }

    public int getId() {
        return id;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public List<OrderItem> getItems() {
        return items;
    }
}
