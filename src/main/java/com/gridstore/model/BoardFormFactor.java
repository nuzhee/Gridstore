package com.gridstore.model;

import java.util.Locale;

public enum BoardFormFactor {
    ATX("ATX"),
    MICRO_ATX("Micro-ATX"),
    MINI_ITX("Mini-ITX");

    private final String label;

    BoardFormFactor(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static BoardFormFactor fromText(String text) {
        String code = text.toUpperCase(Locale.ROOT).replace("-", "").replace(" ", "");
        switch (code) {
            case "ATX":
                return ATX;
            case "MICROATX":
            case "MATX":
                return MICRO_ATX;
            case "MINIITX":
            case "ITX":
                return MINI_ITX;
            default:
                throw new IllegalArgumentException("Enter ATX, Micro-ATX or Mini-ITX.");
        }
    }
}
