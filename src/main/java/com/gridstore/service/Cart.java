package com.gridstore.service;

import com.gridstore.exception.OutOfStockException;
import com.gridstore.exception.ProductChangedException;
import com.gridstore.model.OrderItem;
import com.gridstore.model.PcBuild;
import com.gridstore.model.Product;
import com.gridstore.model.ProductData;
import org.springframework.stereotype.Service;
import org.springframework.web.context.annotation.SessionScope;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@SessionScope
public class Cart {
    private final OrderService orders;
    private final Map<Integer, Integer> quantities = new LinkedHashMap<>();
    private List<OrderItem> reviewedItems = List.of();
    private UUID checkoutKey;

    public Cart(OrderService orders) {
        this.orders = orders;
    }

    public synchronized Map<Integer, Integer> getQuantities() {
        return new LinkedHashMap<>(quantities);
    }

    public synchronized int getAvailableQuantity(int productId, int stock) {
        return Math.max(0, stock - quantities.getOrDefault(productId, 0));
    }

    public List<OrderItem> createOrderItems(Map<Integer, Integer> quantities, List<ProductData> products) {
        List<OrderItem> items = new ArrayList<>();
        for (ProductData product : products) {
            int quantity = quantities.getOrDefault(product.getId(), 0);
            if (quantity > 0) {
                String name = product.getBrand() + " " + product.getModel();
                items.add(new OrderItem(product.getId(), name, product.getPrice(), quantity));
            }
        }
        return items;
    }

    public synchronized void add(ProductData product, int quantity) {
        int id = product.getId();
        int inCart = quantities.getOrDefault(id, 0);

        if (quantity < 1) {
            throw new IllegalStateException("Enter a quantity of at least 1.");
        }

        int available = getAvailableQuantity(id, product.getStock());
        if (quantity > available) {
            String name = product.getBrand() + " " + product.getModel();
            throw new OutOfStockException(name, quantity, available);
        }

        quantities.put(id, inCart + quantity);
        clearReview();
    }

    public synchronized void update(ProductData product, int quantity) {
        int id = product.getId();
        if (!quantities.containsKey(id)) {
            throw new IllegalStateException("This product is not in your cart.");
        }
        if (quantity < 1) {
            throw new IllegalStateException("Enter a quantity of at least 1.");
        }
        if (quantity > product.getStock()) {
            String name = product.getBrand() + " " + product.getModel();
            throw new OutOfStockException(name, quantity, product.getStock());
        }

        quantities.put(id, quantity);
        clearReview();
    }

    public synchronized void addBuild(PcBuild build) {
        List<String> issues = build.getIssues();
        if (!issues.isEmpty()) {
            throw new IllegalStateException(issues.getFirst());
        }
        List<Product> parts = build.getParts();
        for (Product part : parts) {
            if (getAvailableQuantity(part.getId(), part.getStock()) == 0) {
                throw new OutOfStockException(part.getName(), 1, 0);
            }
        }
        for (Product part : parts) {
            int inCart = quantities.getOrDefault(part.getId(), 0);
            quantities.put(part.getId(), inCart + 1);
        }
        clearReview();
    }

    public synchronized void remove(int id) {
        if (quantities.remove(id) != null) {
            clearReview();
        }
    }

    public synchronized UUID review(Map<Integer, Integer> displayedQuantities, List<OrderItem> items) {
        if (!quantities.equals(displayedQuantities) || items.isEmpty() || items.size() != quantities.size()) {
            return null;
        }
        if (!reviewedItems.equals(items)) {
            reviewedItems = List.copyOf(items);
            checkoutKey = UUID.randomUUID();
        }
        return checkoutKey;
    }

    public synchronized int checkout(UUID submittedKey, String username) {
        if (checkoutKey == null || !checkoutKey.equals(submittedKey)) {
            throw new IllegalStateException("Your cart changed. Review it before placing the order.");
        }

        int orderId;
        try {
            orderId = orders.placeOrder(checkoutKey, reviewedItems, username);
        } catch (ProductChangedException error) {
            clearReview();
            throw error;
        }
        quantities.clear();
        clearReview();
        return orderId;
    }

    private void clearReview() {
        reviewedItems = List.of();
        checkoutKey = null;
    }
}
