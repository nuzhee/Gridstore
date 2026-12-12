package com.gridstore.model;

import java.math.BigDecimal;

public final class GraphicsCard extends Product {
    private final int videoMemoryGb;
    private final int lengthMm;
    private final int recommendedPsuWatts;
    private final int eightPinConnectors;
    private final int sixteenPinConnectors;

    public GraphicsCard(int id, long revision, String brand, String model, BigDecimal price, int stock,
                        int videoMemoryGb, int lengthMm, int recommendedPsuWatts, int eightPinConnectors,
                        int sixteenPinConnectors) {
        super(id, revision, brand, model, price, stock);
        if (videoMemoryGb <= 0 || lengthMm <= 0 || recommendedPsuWatts <= 0) {
            throw new IllegalArgumentException("VRAM, card length and recommended PSU wattage must be positive.");
        }
        if (eightPinConnectors < 0 || sixteenPinConnectors < 0) {
            throw new IllegalArgumentException("Power connector counts cannot be negative.");
        }
        this.videoMemoryGb = videoMemoryGb;
        this.lengthMm = lengthMm;
        this.recommendedPsuWatts = recommendedPsuWatts;
        this.eightPinConnectors = eightPinConnectors;
        this.sixteenPinConnectors = sixteenPinConnectors;
    }

    public int getVideoMemoryGb() {
        return videoMemoryGb;
    }

    public int getLengthMm() {
        return lengthMm;
    }

    public int getRecommendedPsuWatts() {
        return recommendedPsuWatts;
    }

    public int getEightPinConnectors() {
        return eightPinConnectors;
    }

    public int getSixteenPinConnectors() {
        return sixteenPinConnectors;
    }

    @Override
    public Category getCategory() {
        return Category.GPU;
    }

    @Override
    public String getSpecifications() {
        return videoMemoryGb + " GB VRAM | " + lengthMm + " mm | Recommended PSU: " + recommendedPsuWatts
                + " W | PCIe power: " + eightPinConnectors + " x 8-pin, " + sixteenPinConnectors + " x 16-pin";
    }
}
