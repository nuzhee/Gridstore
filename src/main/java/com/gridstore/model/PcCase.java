package com.gridstore.model;

import java.math.BigDecimal;
import java.util.List;
import java.util.StringJoiner;

public final class PcCase extends Product {
    private final List<BoardFormFactor> boardFormFactors;
    private final String psuFormFactor;
    private final int maxGpuLengthMm;
    private final Integer maxCoolerHeightMm;
    private final String driveBays;

    public PcCase(int id, long revision, String brand, String model, BigDecimal price, int stock,
                  List<BoardFormFactor> boardFormFactors, String psuFormFactor, int maxGpuLengthMm) {
        this(id, revision, brand, model, price, stock, boardFormFactors, psuFormFactor, maxGpuLengthMm, null, null);
    }

    public PcCase(int id, long revision, String brand, String model, BigDecimal price, int stock,
                  List<BoardFormFactor> boardFormFactors, String psuFormFactor, int maxGpuLengthMm,
                  Integer maxCoolerHeightMm, String driveBays) {
        super(id, revision, brand, model, price, stock);
        if (boardFormFactors.isEmpty() || maxGpuLengthMm <= 0) {
            throw new IllegalArgumentException("Enter the supported motherboard formats and a positive GPU length.");
        }
        if (maxCoolerHeightMm != null && maxCoolerHeightMm <= 0) {
            throw new IllegalArgumentException("Maximum cooler height must be positive.");
        }
        this.boardFormFactors = List.copyOf(boardFormFactors);
        this.psuFormFactor = specCode(psuFormFactor, "Supported PSU form factor");
        this.maxGpuLengthMm = maxGpuLengthMm;
        this.maxCoolerHeightMm = maxCoolerHeightMm;
        this.driveBays = driveBays == null ? "" : driveBays.strip();
    }

    public List<BoardFormFactor> getBoardFormFactors() {
        return boardFormFactors;
    }

    public String getBoardFormFactorsText() {
        StringJoiner text = new StringJoiner(", ");
        for (BoardFormFactor formFactor : boardFormFactors) {
            text.add(formFactor.getLabel());
        }
        return text.toString();
    }

    public String getPsuFormFactor() {
        return psuFormFactor;
    }

    public int getMaxGpuLengthMm() {
        return maxGpuLengthMm;
    }

    public Integer getMaxCoolerHeightMm() {
        return maxCoolerHeightMm;
    }

    public String getDriveBays() {
        return driveBays;
    }

    @Override
    public Category getCategory() {
        return Category.CASE;
    }

    @Override
    public String getSpecifications() {
        return "Boards: " + getBoardFormFactorsText() + " | PSU: " + psuFormFactor + " | GPU up to " + maxGpuLengthMm + " mm";
    }
}
