package com.gridstore.model;

import java.math.BigDecimal;

public final class MemoryKit extends Product {
    private final String memoryType;
    private final int capacityGb;
    private final Integer moduleCount;
    private final Integer ratedSpeed;

    public MemoryKit(int id, long revision, String brand, String model, BigDecimal price, int stock,
                     String memoryType, int capacityGb) {
        this(id, revision, brand, model, price, stock, memoryType, capacityGb, null, null);
    }

    public MemoryKit(int id, long revision, String brand, String model, BigDecimal price, int stock,
                     String memoryType, int capacityGb, Integer moduleCount, Integer ratedSpeed) {
        super(id, revision, brand, model, price, stock);
        if (capacityGb <= 0) {
            throw new IllegalArgumentException("Memory capacity must be positive.");
        }
        if (moduleCount != null && moduleCount <= 0) {
            throw new IllegalArgumentException("Module count must be positive.");
        }
        if (ratedSpeed != null && ratedSpeed <= 0) {
            throw new IllegalArgumentException("Rated memory speed must be positive.");
        }
        this.memoryType = specCode(memoryType, "Memory type");
        this.capacityGb = capacityGb;
        this.moduleCount = moduleCount;
        this.ratedSpeed = ratedSpeed;
    }

    public String getMemoryType() {
        return memoryType;
    }

    public int getCapacityGb() {
        return capacityGb;
    }

    public Integer getModuleCount() {
        return moduleCount;
    }

    public Integer getRatedSpeed() {
        return ratedSpeed;
    }

    @Override
    public Category getCategory() {
        return Category.RAM;
    }

    @Override
    public String getSpecifications() {
        String details = memoryType + " | " + capacityGb + " GB";
        if (moduleCount != null) {
            details += " | " + moduleCount + " modules";
        }
        if (ratedSpeed != null) {
            details += " | Rated " + ratedSpeed + " MT/s";
        }
        return details;
    }
}
