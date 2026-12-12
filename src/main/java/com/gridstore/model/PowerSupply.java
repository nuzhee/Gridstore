package com.gridstore.model;

import java.math.BigDecimal;

public final class PowerSupply extends Product {
    private final int watts;
    private final String formFactor;
    private final int eightPinConnectors;
    private final int sixteenPinConnectors;

    public PowerSupply(int id, long revision, String brand, String model, BigDecimal price, int stock,
                       int watts, String formFactor, int eightPinConnectors, int sixteenPinConnectors) {
        super(id, revision, brand, model, price, stock);
        if (watts <= 0) {
            throw new IllegalArgumentException("Power supply wattage must be positive.");
        }
        if (eightPinConnectors < 0 || sixteenPinConnectors < 0) {
            throw new IllegalArgumentException("Power connector counts cannot be negative.");
        }
        this.watts = watts;
        this.formFactor = specCode(formFactor, "PSU form factor");
        this.eightPinConnectors = eightPinConnectors;
        this.sixteenPinConnectors = sixteenPinConnectors;
    }

    public int getWatts() {
        return watts;
    }

    public String getFormFactor() {
        return formFactor;
    }

    public int getEightPinConnectors() {
        return eightPinConnectors;
    }

    public int getSixteenPinConnectors() {
        return sixteenPinConnectors;
    }

    @Override
    public Category getCategory() {
        return Category.PSU;
    }

    @Override
    public String getSpecifications() {
        return watts + " W | " + formFactor + " | PCIe power: " + eightPinConnectors
                + " x 6+2-pin, " + sixteenPinConnectors + " x 16-pin";
    }
}
