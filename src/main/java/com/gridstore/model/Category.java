package com.gridstore.model;

public enum Category {
    CPU("Processors", "Processor", true),
    MOTHERBOARD("Motherboards", "Motherboard", true),
    RAM("Memory kits", "Memory kit", true),
    GPU("Graphics cards", "Graphics card", false),
    PSU("Power supplies", "Power supply", false),
    CASE("Cases", "Case", false),
    COOLER("CPU coolers", "CPU cooler", false),
    STORAGE("Storage drives", "Storage drive", false);

    private final String label;
    private final String slotLabel;
    private final boolean requiredForBuild;

    Category(String label, String slotLabel, boolean requiredForBuild) {
        this.label = label;
        this.slotLabel = slotLabel;
        this.requiredForBuild = requiredForBuild;
    }

    public String getLabel() {
        return label;
    }

    public String getSlotLabel() {
        return slotLabel;
    }

    public boolean isRequiredForBuild() {
        return requiredForBuild;
    }
}
