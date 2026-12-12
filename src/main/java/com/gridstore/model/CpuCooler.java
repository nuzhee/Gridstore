package com.gridstore.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class CpuCooler extends Product {
    private final List<String> sockets = new ArrayList<>();
    private final int heightMm;

    public CpuCooler(int id, long revision, String brand, String model, BigDecimal price, int stock,
                     String supportedSockets, int heightMm) {
        super(id, revision, brand, model, price, stock);
        String socketList = required(supportedSockets, "Supported CPU sockets");
        for (String socket : socketList.split(",", -1)) {
            sockets.add(socketCode(socket));
        }
        if (heightMm <= 0) {
            throw new IllegalArgumentException("Cooler height must be positive.");
        }
        this.heightMm = heightMm;
    }

    public String getSupportedSockets() {
        return String.join(", ", sockets);
    }

    public int getHeightMm() {
        return heightMm;
    }

    public boolean supportsSocket(String socket) {
        return sockets.contains(socketCode(socket));
    }

    private static String socketCode(String socket) {
        return specCode(socket, "CPU socket").replace(" ", "");
    }

    @Override
    public Category getCategory() {
        return Category.COOLER;
    }

    @Override
    public String getSpecifications() {
        return heightMm + " mm tall | Sockets: " + getSupportedSockets();
    }
}
