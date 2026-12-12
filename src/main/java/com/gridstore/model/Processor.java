package com.gridstore.model;

import java.math.BigDecimal;

public final class Processor extends Product {
    private final String socket;

    public Processor(int id, long revision, String brand, String model, BigDecimal price, int stock, String socket) {
        super(id, revision, brand, model, price, stock);
        this.socket = specCode(socket, "CPU socket");
    }

    public String getSocket() {
        return socket;
    }

    @Override
    public Category getCategory() {
        return Category.CPU;
    }

    @Override
    public String getSpecifications() {
        return "CPU socket: " + socket;
    }
}
