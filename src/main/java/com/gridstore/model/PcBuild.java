package com.gridstore.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

public class PcBuild {
    // A new choice replaces the previous part in the same slot.
    private final EnumMap<Category, Product> parts = new EnumMap<>(Category.class);

    public void select(Product product) {
        parts.put(product.getCategory(), product);
    }

    public PcBuild withPart(Product product) {
        PcBuild preview = new PcBuild();
        preview.parts.putAll(parts);
        preview.select(product);
        return preview;
    }

    public Product get(Category category) {
        return parts.get(category);
    }

    public List<Product> getParts() {
        return new ArrayList<>(parts.values());
    }

    public BigDecimal getTotal() {
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        for (Product part : parts.values()) {
            total = total.add(part.getPrice());
        }
        return total;
    }

    public List<String> getIssues() {
        List<String> issues = new ArrayList<>();
        for (Category category : Category.values()) {
            Product part = get(category);
            if (part == null) {
                if (category.isRequiredForBuild()) {
                    issues.add("Select a part from " + category.getLabel() + ".");
                }
            } else if (part.getStock() == 0) {
                issues.add(part.getName() + " is out of stock.");
            }
        }
        for (BuildCheck check : getChecks()) {
            if (check.blocksBuild()) {
                issues.add(check.getDetail());
            }
        }
        return issues;
    }

    public List<BuildCheck> getChecks() {
        return getChecks(null);
    }

    public List<BuildCheck> getChecks(Category category) {
        Processor processor = (Processor) get(Category.CPU);
        Motherboard board = (Motherboard) get(Category.MOTHERBOARD);
        MemoryKit memory = (MemoryKit) get(Category.RAM);
        GraphicsCard graphics = (GraphicsCard) get(Category.GPU);
        PowerSupply power = (PowerSupply) get(Category.PSU);
        PcCase pcCase = (PcCase) get(Category.CASE);
        CpuCooler cooler = (CpuCooler) get(Category.COOLER);
        StorageDrive drive = (StorageDrive) get(Category.STORAGE);

        List<BuildCheck> checks = new ArrayList<>();
        if (appliesTo(category, Category.CPU, Category.MOTHERBOARD)) {
            checks.add(checkSocket(processor, board));
        }
        if (appliesTo(category, Category.MOTHERBOARD, Category.RAM)) {
            checks.add(checkMemory(board, memory));
        }
        if (appliesTo(category, Category.MOTHERBOARD, Category.CASE)) {
            checks.add(checkBoardFit(board, pcCase));
        }
        if (appliesTo(category, Category.GPU, Category.CASE)) {
            checks.add(checkGraphicsLength(graphics, pcCase));
        }
        if (appliesTo(category, Category.PSU, Category.CASE)) {
            checks.add(checkPowerFormat(power, pcCase));
        }
        if (appliesTo(category, Category.GPU, Category.PSU)) {
            checks.add(checkGraphicsPower(graphics, power));
        }
        if (appliesTo(category, Category.CPU, Category.COOLER)) {
            checks.add(checkCoolerSocket(processor, cooler));
        }
        if (appliesTo(category, Category.COOLER, Category.CASE)) {
            checks.add(checkCoolerHeight(cooler, pcCase));
        }
        if (appliesTo(category, Category.STORAGE, Category.MOTHERBOARD)) {
            checks.add(checkDriveConnection(drive, board));
        }
        if (appliesTo(category, Category.STORAGE, Category.CASE)) {
            checks.add(checkDriveBay(drive, pcCase));
        }
        return checks;
    }

    private static boolean appliesTo(Category category, Category first, Category second) {
        return category == null || category == first || category == second;
    }

    private BuildCheck checkSocket(Processor processor, Motherboard board) {
        String name = "CPU socket";
        if (processor == null || board == null) {
            return new BuildCheck(name, BuildCheck.Status.WAITING, "Choose a processor and motherboard.");
        }
        if (!sameCode(processor.getSocket(), board.getSocket())) {
            String detail = "Processor uses " + processor.getSocket() + ", board uses " + board.getSocket() + ".";
            return new BuildCheck(name, BuildCheck.Status.PROBLEM, detail);
        }
        return new BuildCheck(name, BuildCheck.Status.OK, board.getSocket());
    }

    private BuildCheck checkMemory(Motherboard board, MemoryKit memory) {
        String name = "Memory / board";
        if (board == null || memory == null) {
            return new BuildCheck(name, BuildCheck.Status.WAITING, "Choose a motherboard and memory kit.");
        }
        if (!sameCode(board.getMemoryType(), memory.getMemoryType())) {
            String detail = "Board needs " + board.getMemoryType() + ", kit is " + memory.getMemoryType() + ".";
            return new BuildCheck(name, BuildCheck.Status.PROBLEM, detail);
        }
        Integer maxMemory = board.getMaxMemoryGb();
        if (maxMemory != null && memory.getCapacityGb() > maxMemory) {
            String detail = "Kit has " + memory.getCapacityGb() + " GB, board supports up to " + maxMemory + " GB.";
            return new BuildCheck(name, BuildCheck.Status.PROBLEM, detail);
        }
        Integer slots = board.getMemorySlots();
        Integer modules = memory.getModuleCount();
        if (slots != null && modules != null && modules > slots) {
            String detail = "Kit needs " + modules + " slots, board has " + slots + ".";
            return new BuildCheck(name, BuildCheck.Status.PROBLEM, detail);
        }
        if (maxMemory == null || slots == null || modules == null) {
            return new BuildCheck(name, BuildCheck.Status.UNKNOWN,
                    "The catalog is missing the board's memory limits or the kit's module count.");
        }
        String detail = memory.getMemoryType() + " | " + memory.getCapacityGb() + "/" + maxMemory + " GB | "
                + modules + "/" + slots + " slots";
        return new BuildCheck(name, BuildCheck.Status.OK, detail);
    }

    private BuildCheck checkCoolerSocket(Processor processor, CpuCooler cooler) {
        String name = "Cooler socket";
        if (processor == null || cooler == null) {
            return new BuildCheck(name, BuildCheck.Status.WAITING, "Choose a processor and cooler.");
        }
        String socket = processor.getSocket();
        if (!cooler.supportsSocket(socket)) {
            return new BuildCheck(name, BuildCheck.Status.PROBLEM, cooler.getName() + " does not support " + socket + ".");
        }
        return new BuildCheck(name, BuildCheck.Status.OK, "Cooler supports " + socket + ".");
    }

    private BuildCheck checkBoardFit(Motherboard board, PcCase pcCase) {
        String name = "Board / case";
        if (board == null || pcCase == null) {
            return new BuildCheck(name, BuildCheck.Status.WAITING, "Choose a motherboard and case.");
        }
        BoardFormFactor formFactor = board.getFormFactor();
        if (formFactor == null) {
            return new BuildCheck(name, BuildCheck.Status.UNKNOWN, "The catalog is missing the board's form factor.");
        }
        if (!pcCase.getBoardFormFactors().contains(formFactor)) {
            String detail = "Board is " + formFactor.getLabel() + ", case supports " + pcCase.getBoardFormFactorsText() + ".";
            return new BuildCheck(name, BuildCheck.Status.PROBLEM, detail);
        }
        return new BuildCheck(name, BuildCheck.Status.OK, formFactor.getLabel() + " fits the case.");
    }

    private BuildCheck checkGraphicsLength(GraphicsCard graphics, PcCase pcCase) {
        String name = "GPU length";
        if (graphics == null || pcCase == null) {
            return new BuildCheck(name, BuildCheck.Status.WAITING, "Choose a graphics card and case.");
        }
        String detail = graphics.getLengthMm() + " mm card / " + pcCase.getMaxGpuLengthMm() + " mm case limit";
        if (graphics.getLengthMm() > pcCase.getMaxGpuLengthMm()) {
            return new BuildCheck(name, BuildCheck.Status.PROBLEM, detail);
        }
        return new BuildCheck(name, BuildCheck.Status.OK, detail);
    }

    private BuildCheck checkPowerFormat(PowerSupply power, PcCase pcCase) {
        String name = "PSU / case";
        if (power == null || pcCase == null) {
            return new BuildCheck(name, BuildCheck.Status.WAITING, "Choose a power supply and case.");
        }
        if (!sameCode(power.getFormFactor(), pcCase.getPsuFormFactor())) {
            String detail = "PSU is " + power.getFormFactor() + ", case supports " + pcCase.getPsuFormFactor() + ".";
            return new BuildCheck(name, BuildCheck.Status.PROBLEM, detail);
        }
        return new BuildCheck(name, BuildCheck.Status.OK, power.getFormFactor() + " fits the case mount.");
    }

    private BuildCheck checkGraphicsPower(GraphicsCard graphics, PowerSupply power) {
        String name = "GPU power";
        if (graphics == null || power == null) {
            return new BuildCheck(name, BuildCheck.Status.WAITING, "Choose a graphics card and power supply.");
        }
        String wattage = power.getWatts() + " W available / " + graphics.getRecommendedPsuWatts() + " W recommended";
        List<String> problems = new ArrayList<>();
        if (power.getWatts() < graphics.getRecommendedPsuWatts()) {
            problems.add(wattage);
        }
        if (power.getEightPinConnectors() < graphics.getEightPinConnectors()) {
            problems.add("graphics card needs " + graphics.getEightPinConnectors() + " x 8-pin");
        }
        if (power.getSixteenPinConnectors() < graphics.getSixteenPinConnectors()) {
            problems.add("graphics card needs " + graphics.getSixteenPinConnectors() + " x native 16-pin");
        }
        if (!problems.isEmpty()) {
            return new BuildCheck(name, BuildCheck.Status.PROBLEM, String.join(" | ", problems));
        }
        return new BuildCheck(name, BuildCheck.Status.OK, wattage + " | matching connectors");
    }

    private static boolean sameCode(String first, String second) {
        return first.replace(" ", "").equalsIgnoreCase(second.replace(" ", ""));
    }

    private BuildCheck checkCoolerHeight(CpuCooler cooler, PcCase pcCase) {
        String name = "Cooler height";
        if (cooler == null || pcCase == null) {
            return new BuildCheck(name, BuildCheck.Status.WAITING, "Choose a cooler and a case.");
        }
        Integer limit = pcCase.getMaxCoolerHeightMm();
        if (limit == null) {
            return new BuildCheck(name, BuildCheck.Status.UNKNOWN, "Maximum cooler height is missing for " + pcCase.getName() + ".");
        }
        String detail = cooler.getHeightMm() + " mm cooler / " + limit + " mm case limit";
        BuildCheck.Status status = cooler.getHeightMm() > limit ? BuildCheck.Status.PROBLEM : BuildCheck.Status.OK;
        return new BuildCheck(name, status, detail);
    }

    private BuildCheck checkDriveConnection(StorageDrive drive, Motherboard board) {
        String name = "Drive / board";
        if (drive == null || board == null) {
            return new BuildCheck(name, BuildCheck.Status.WAITING, "Choose a storage drive and motherboard.");
        }
        String connections = board.getStorageConnections();
        if (connections.isEmpty()) {
            return new BuildCheck(name, BuildCheck.Status.UNKNOWN, "Storage connections are missing for " + board.getName() + ".");
        }
        String required = drive.getRequiredConnection();
        if (!includesCode(connections, required)) {
            return new BuildCheck(name, BuildCheck.Status.PROBLEM, drive.getName() + " needs " + required
                    + ". The board supports " + connections + ".");
        }
        return new BuildCheck(name, BuildCheck.Status.OK, required + " is supported.");
    }

    private BuildCheck checkDriveBay(StorageDrive drive, PcCase pcCase) {
        String name = "Drive / case";
        if (drive == null || pcCase == null) {
            return new BuildCheck(name, BuildCheck.Status.WAITING, "Choose a storage drive and case.");
        }
        if (drive.isM2()) {
            return new BuildCheck(name, BuildCheck.Status.OK, "The M.2 drive mounts on the motherboard.");
        }
        String bays = pcCase.getDriveBays();
        if (bays.isEmpty()) {
            return new BuildCheck(name, BuildCheck.Status.UNKNOWN, "Drive bay sizes are missing for " + pcCase.getName() + ".");
        }
        if (!includesCode(bays, drive.getFormFactor())) {
            return new BuildCheck(name, BuildCheck.Status.PROBLEM, drive.getName() + " needs a " + drive.getFormFactor()
                    + " bay. The case supports " + bays + ".");
        }
        return new BuildCheck(name, BuildCheck.Status.OK, drive.getFormFactor() + " fits a case bay.");
    }

    private static boolean includesCode(String list, String expected) {
        for (String entry : list.split(",")) {
            if (sameCode(entry, expected)) {
                return true;
            }
        }
        return false;
    }
}
