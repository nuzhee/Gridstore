package com.gridstore.repository;

import com.gridstore.model.Order;
import com.gridstore.model.OrderData;
import com.gridstore.model.OrderItem;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Repository
public class JdbcOrderRepository implements OrderRepository {
    private final JdbcTemplate jdbcTemplate;

    public JdbcOrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<OrderData> findAll() {
        String sql = """
                SELECT o.id, o.created_at, o.status, SUM(i.unit_price * i.quantity) AS total
                FROM public.orders o
                JOIN public.order_items i ON i.order_id = o.id
                GROUP BY o.id
                ORDER BY o.id DESC
                """;
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(OrderData.class));
    }

    @Override
    public List<OrderData> findByCustomer(String username) {
        String sql = """
                SELECT o.id, o.created_at, o.status, SUM(i.unit_price * i.quantity) AS total
                FROM public.orders o
                JOIN public.order_items i ON i.order_id = o.id
                WHERE o.customer_username = ?
                GROUP BY o.id
                ORDER BY o.id DESC
                """;
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(OrderData.class), username);
    }

    @Override
    public Order findById(int id) {
        String sql = """
                SELECT o.created_at, i.product_id, i.product_name, i.unit_price, i.quantity
                FROM public.orders o
                JOIN public.order_items i ON i.order_id = o.id
                WHERE o.id = ?
                ORDER BY i.product_id
                """;
        return jdbcTemplate.query(sql, rows -> {
            if (!rows.next()) {
                return null;
            }

            OffsetDateTime createdAt = rows.getObject("created_at", OffsetDateTime.class);
            List<OrderItem> items = new ArrayList<>();
            do {
                int productId = rows.getInt("product_id");
                String name = rows.getString("product_name");
                BigDecimal price = rows.getBigDecimal("unit_price");
                int quantity = rows.getInt("quantity");
                items.add(new OrderItem(productId, name, price, quantity));
            } while (rows.next());
            return new Order(id, createdAt, items);
        }, id);
    }

    @Override
    public boolean updateStatus(int id, String currentStatus, String nextStatus) {
        String sql = "UPDATE public.orders SET status = ? WHERE id = ? AND status = ?";
        return jdbcTemplate.update(sql, nextStatus, id, currentStatus) == 1;
    }

    @Override
    public boolean insert(UUID checkoutKey, String username) {
        String sql = """
                INSERT INTO public.orders (checkout_key, customer_username)
                VALUES (?, ?)
                ON CONFLICT (checkout_key) DO NOTHING
                """;
        return jdbcTemplate.update(sql, checkoutKey, username) == 1;
    }

    @Override
    public Integer findIdByCheckoutKey(UUID checkoutKey, String username) {
        String sql = """
                SELECT id
                FROM public.orders
                WHERE checkout_key = ?
                  AND customer_username IS NOT DISTINCT FROM ?
                """;
        List<Integer> ids = jdbcTemplate.queryForList(sql, Integer.class, checkoutKey, username);
        if (ids.isEmpty()) {
            return null;
        }
        return ids.getFirst();
    }

    @Override
    public void insertItem(int orderId, OrderItem item) {
        String sql = """
                INSERT INTO public.order_items (order_id, product_id, product_name, unit_price, quantity)
                VALUES (?, ?, ?, ?, ?)
                """;
        jdbcTemplate.update(sql, orderId, item.getProductId(), item.getProductName(), item.getUnitPrice(),
                item.getQuantity());
    }
}
