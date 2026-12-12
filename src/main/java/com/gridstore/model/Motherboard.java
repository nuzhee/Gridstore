package com.gridstore.model;

import java.math.BigDecimal;

public final class Motherboard extends Product {
    private final String socket;
    private final String memoryType;
    private final BoardFormFactor formFactor;
    private final Integer memorySlots;
    private final Integer maxMemoryGb;
    private final String storageConnections;

    public Motherboard(int id, long revision, String brand, String model, BigDecimal price, int stock,
                       String socket, String memoryType) {
        this(id, revision, brand, model, price, stock, socket, memoryType, null, null, null);
    }

    public Motherboard(int id, long revision, String brand, String model, BigDecimal price, int stock,
                       String socket, String memoryType, BoardFormFactor formFactor, Integer memorySlots,
                       Integer maxMemoryGb) {
        this(id, revision, brand, model, price, stock, socket, memoryType, formFactor, memorySlots, maxMemoryGb, null);
    }

    public Motherboard(int id, long revision, String brand, String model, BigDecimal price, int stock,
                       String socket, String memoryType, BoardFormFactor formFactor, Integer memorySlots,
                       Integer maxMemoryGb, String storageConnections) {
        super(id, revision, brand, model, price, stock);
        if (memorySlots != null && memorySlots <= 0) {
            throw new IllegalArgumentException("Memory slot count must be positive.");
        }
        if (maxMemoryGb != null && maxMemoryGb <= 0) {
            throw new IllegalArgumentException("Maximum memory capacity must be positive.");
        }
        this.socket = specCode(socket, "Board socket");
        this.memoryType = specCode(memoryType, "Supported memory type");
        this.formFactor = formFactor;
        this.memorySlots = memorySlots;
        this.maxMemoryGb = maxMemoryGb;
        this.storageConnections = storageConnections == null ? "" : storageConnections.strip();
    }

    public String getSocket() {
        return socket;
    }

    public String getMemoryType() {
        return memoryType;
    }

    public BoardFormFactor getFormFactor() {
        return formFactor;
    }

    public Integer getMemorySlots() {
        return memorySlots;
    }

    public Integer getMaxMemoryGb() {
        return maxMemoryGb;
    }

    public String getStorageConnections() {
        return storageConnections;
    }

    @Override
    public Category getCategory() {
        return Category.MOTHERBOARD;
    }

    @Override
    public String getSpecifications() {
        String details = "CPU socket: " + socket + " | Memory: " + memoryType;
        if (formFactor != null) {
            details += " | " + formFactor.getLabel();
        }
        if (memorySlots != null) {
            details += " | " + memorySlots + " slots";
        }
        if (maxMemoryGb != null) {
            details += " | Up to " + maxMemoryGb + " GB";
        }
        return details;
    }
}
