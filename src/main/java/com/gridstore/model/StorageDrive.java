package com.gridstore.model;

import java.math.BigDecimal;
import java.util.Locale;

public final class StorageDrive extends Product {
    private final String driveType;
    private final int capacityGb;
    private final String interfaceType;
    private final String formFactor;

    public StorageDrive(int id, long revision, String brand, String model, BigDecimal price, int stock,
                        String driveType, int capacityGb, String interfaceType, String formFactor) {
        super(id, revision, brand, model, price, stock);
        this.driveType = specCode(driveType, "Drive type");
        if (!this.driveType.equals("SSD") && !this.driveType.equals("HDD")) {
            throw new IllegalArgumentException("Drive type must be SSD or HDD.");
        }
        if (capacityGb <= 0) {
            throw new IllegalArgumentException("Drive capacity must be positive.");
        }
        this.capacityGb = capacityGb;
        this.interfaceType = required(interfaceType, "Drive interface");
        this.formFactor = required(formFactor, "Drive form factor");
    }

    public String getDriveType() {
        return driveType;
    }

    public int getCapacityGb() {
        return capacityGb;
    }

    public String getInterfaceType() {
        return interfaceType;
    }

    public String getFormFactor() {
        return formFactor;
    }

    public boolean isM2() {
        return formFactor.toUpperCase(Locale.ROOT).startsWith("M.2");
    }

    public String getRequiredConnection() {
        String connection = interfaceType;
        String upperInterface = interfaceType.toUpperCase(Locale.ROOT);
        if (upperInterface.startsWith("SATA")) {
            connection = "SATA";
        } else if (isM2() && upperInterface.contains("NVME")) {
            connection = "NVMe";
        }
        return isM2() ? connection + " " + formFactor : connection;
    }

    @Override
    public Category getCategory() {
        return Category.STORAGE;
    }

    @Override
    public String getSpecifications() {
        return driveType + " | " + capacityGb + " GB | " + interfaceType + " | " + formFactor;
    }
}
