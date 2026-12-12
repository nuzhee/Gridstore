package com.gridstore.repository;

import com.gridstore.model.Order;
import com.gridstore.model.OrderData;
import com.gridstore.model.OrderItem;

import java.util.List;
import java.util.UUID;

public interface OrderRepository {
    List<OrderData> findAll();

    List<OrderData> findByCustomer(String username);

    Order findById(int id);

    boolean updateStatus(int id, String currentStatus, String nextStatus);

    boolean insert(UUID checkoutKey, String username);

    Integer findIdByCheckoutKey(UUID checkoutKey, String username);

    void insertItem(int orderId, OrderItem item);
}
