package com.gridstore.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

public abstract class Product {
    private final int id;
    private final long revision;
    private final String brand;
    private final String model;
    private final BigDecimal price;
    private final int stock;

    protected Product(int id, long revision, String brand, String model, BigDecimal price, int stock) {
        this.brand = required(brand, "Brand");
        this.model = required(model, "Model");
        this.price = validatePrice(price);
        if (stock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative.");
        }
        this.id = id;
        this.revision = revision;
        this.stock = stock;
    }

    public static BigDecimal validatePrice(BigDecimal price) {
        if (price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("Price must be positive.");
        }
        if (price.compareTo(new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException("Maximum price is 9999999999.99.");
        }
        try {
            return price.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException error) {
            throw new IllegalArgumentException("Price can have at most two decimal places.");
        }
    }

    protected static String required(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value.strip();
    }

    protected static String specCode(String value, String label) {
        return required(value, label).toUpperCase(Locale.ROOT);
    }

    public int getId() {
        return id;
    }

    public long getRevision() {
        return revision;
    }

    public String getBrand() {
        return brand;
    }

    public String getModel() {
        return model;
    }

    public String getName() {
        return brand + " " + model;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getStock() {
        return stock;
    }

    public abstract Category getCategory();
    public abstract String getSpecifications();
}
