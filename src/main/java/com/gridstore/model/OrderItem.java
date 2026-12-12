package com.gridstore.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public final class OrderItem {
    private final int productId;
    private final String productName;
    private final BigDecimal unitPrice;
    private final int quantity;

    public OrderItem(int productId, String productName, BigDecimal unitPrice, int quantity) {
        if (productId <= 0 || productName == null || productName.isBlank()
                || unitPrice == null || unitPrice.signum() <= 0 || quantity <= 0) {
            throw new IllegalArgumentException("Invalid order item.");
        }
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public int getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getSubtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof OrderItem other)) {
            return false;
        }
        return productId == other.productId && quantity == other.quantity
                && productName.equals(other.productName)
                && unitPrice.compareTo(other.unitPrice) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(productId, productName, unitPrice.stripTrailingZeros(), quantity);
    }

    @Override
    public String toString() {
        return productName + " (#" + productId + "), " + quantity + " x " + unitPrice + " KGS";
    }

    public static long count(List<OrderItem> items) {
        long count = 0;
        for (OrderItem item : items) {
            count += item.getQuantity();
        }
        return count;
    }

    public static BigDecimal total(List<OrderItem> items) {
        BigDecimal sum = BigDecimal.ZERO.setScale(2);
        for (OrderItem item : items) {
            sum = sum.add(item.getSubtotal());
        }
        return sum;
    }
}
