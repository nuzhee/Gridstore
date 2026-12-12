package com.gridstore.service;

import com.gridstore.exception.OutOfStockException;
import com.gridstore.exception.ProductChangedException;
import com.gridstore.model.Order;
import com.gridstore.model.OrderData;
import com.gridstore.model.OrderItem;
import com.gridstore.model.ProductData;
import com.gridstore.repository.OrderRepository;
import com.gridstore.repository.ProductRepository;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final ProductRepository products;

    public OrderService(OrderRepository orders, ProductRepository products) {
        this.orders = orders;
        this.products = products;
    }

    public List<OrderData> getOrders() {
        return orders.findAll();
    }

    public List<OrderData> getCustomerOrders(String username) {
        return orders.findByCustomer(username);
    }

    public Order getOrder(int id) {
        return orders.findById(id);
    }

    public boolean advanceStatus(int id, String currentStatus) {
        String nextStatus;
        if ("NEW".equals(currentStatus)) {
            nextStatus = "PROCESSING";
        } else if ("PROCESSING".equals(currentStatus)) {
            nextStatus = "COMPLETED";
        } else {
            return false;
        }
        return orders.updateStatus(id, currentStatus, nextStatus);
    }

    @Transactional
    public int placeOrder(UUID checkoutKey, List<OrderItem> items, String username) {
        if (items.isEmpty()) {
            throw new IllegalArgumentException("The cart is empty.");
        }

        boolean created = orders.insert(checkoutKey, username);
        Integer orderId = orders.findIdByCheckoutKey(checkoutKey, username);
        if (orderId == null) {
            throw new DataRetrievalFailureException("Could not find the confirmed order.");
        }
        if (created) {
            saveItems(orderId, items);
        }
        return orderId;
    }

    private void saveItems(int orderId, List<OrderItem> items) {
        List<OrderItem> sortedItems = new ArrayList<>(items);
        // Lock products in the same order during concurrent checkouts.
        sortedItems.sort(Comparator.comparingInt(OrderItem::getProductId));
        for (OrderItem item : sortedItems) {
            int productId = item.getProductId();
            ProductData product = products.findForUpdate(productId);
            checkItem(product, item);
            products.decreaseStock(productId, item.getQuantity());
            orders.insertItem(orderId, item);
        }
    }

    private void checkItem(ProductData product, OrderItem item) {
        if (product == null) {
            throw new ProductChangedException(item.getProductName() + " is no longer in the catalog.");
        }
        String name = product.getBrand() + " " + product.getModel();
        if (!name.equals(item.getProductName()) || product.getPrice().compareTo(item.getUnitPrice()) != 0) {
            throw new ProductChangedException(item.getProductName() + " changed.");
        }
        if (product.getStock() < item.getQuantity()) {
            throw new OutOfStockException(name, item.getQuantity(), product.getStock());
        }
    }
}
