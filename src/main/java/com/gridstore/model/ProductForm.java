package com.gridstore.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ProductForm {
    private int id;
    private long revision;
    private Category category;
    private String brand;
    private String model;
    private BigDecimal price;
    private int stock;
    private String socket;
    private String memoryType;
    private BoardFormFactor boardFormFactor;
    private Integer memorySlots;
    private Integer maxMemoryGb;
    private String storageConnections;
    private Integer capacityGb;
    private Integer moduleCount;
    private Integer ratedSpeed;
    private Integer videoMemoryGb;
    private Integer lengthMm;
    private Integer recommendedPsuWatts;
    private Integer eightPinConnectors;
    private Integer sixteenPinConnectors;
    private Integer watts;
    private String psuFormFactor;
    private String boardFormFactors;
    private Integer maxGpuLengthMm;
    private Integer maxCoolerHeightMm;
    private String driveBays;
    private String supportedSockets;
    private Integer coolerHeightMm;
    private String driveType;
    private String driveInterface;
    private String driveFormFactor;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public long getRevision() {
        return revision;
    }

    public void setRevision(long revision) {
        this.revision = revision;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public String getSocket() {
        return socket;
    }

    public void setSocket(String socket) {
        this.socket = socket;
    }

    public String getMemoryType() {
        return memoryType;
    }

    public void setMemoryType(String memoryType) {
        this.memoryType = memoryType;
    }

    public BoardFormFactor getBoardFormFactor() {
        return boardFormFactor;
    }

    public void setBoardFormFactor(BoardFormFactor boardFormFactor) {
        this.boardFormFactor = boardFormFactor;
    }

    public Integer getMemorySlots() {
        return memorySlots;
    }

    public void setMemorySlots(Integer memorySlots) {
        this.memorySlots = memorySlots;
    }

    public Integer getMaxMemoryGb() {
        return maxMemoryGb;
    }

    public void setMaxMemoryGb(Integer maxMemoryGb) {
        this.maxMemoryGb = maxMemoryGb;
    }

    public String getStorageConnections() {
        return storageConnections;
    }

    public void setStorageConnections(String storageConnections) {
        this.storageConnections = storageConnections;
    }

    public Integer getCapacityGb() {
        return capacityGb;
    }

    public void setCapacityGb(Integer capacityGb) {
        this.capacityGb = capacityGb;
    }

    public Integer getModuleCount() {
        return moduleCount;
    }

    public void setModuleCount(Integer moduleCount) {
        this.moduleCount = moduleCount;
    }

    public Integer getRatedSpeed() {
        return ratedSpeed;
    }

    public void setRatedSpeed(Integer ratedSpeed) {
        this.ratedSpeed = ratedSpeed;
    }

    public Integer getVideoMemoryGb() {
        return videoMemoryGb;
    }

    public void setVideoMemoryGb(Integer videoMemoryGb) {
        this.videoMemoryGb = videoMemoryGb;
    }

    public Integer getLengthMm() {
        return lengthMm;
    }

    public void setLengthMm(Integer lengthMm) {
        this.lengthMm = lengthMm;
    }

    public Integer getRecommendedPsuWatts() {
        return recommendedPsuWatts;
    }

    public void setRecommendedPsuWatts(Integer recommendedPsuWatts) {
        this.recommendedPsuWatts = recommendedPsuWatts;
    }

    public Integer getEightPinConnectors() {
        return eightPinConnectors;
    }

    public void setEightPinConnectors(Integer eightPinConnectors) {
        this.eightPinConnectors = eightPinConnectors;
    }

    public Integer getSixteenPinConnectors() {
        return sixteenPinConnectors;
    }

    public void setSixteenPinConnectors(Integer sixteenPinConnectors) {
        this.sixteenPinConnectors = sixteenPinConnectors;
    }

    public Integer getWatts() {
        return watts;
    }

    public void setWatts(Integer watts) {
        this.watts = watts;
    }

    public String getPsuFormFactor() {
        return psuFormFactor;
    }

    public void setPsuFormFactor(String psuFormFactor) {
        this.psuFormFactor = psuFormFactor;
    }

    public String getBoardFormFactors() {
        return boardFormFactors;
    }

    public void setBoardFormFactors(String boardFormFactors) {
        this.boardFormFactors = boardFormFactors;
    }

    public Integer getMaxGpuLengthMm() {
        return maxGpuLengthMm;
    }

    public void setMaxGpuLengthMm(Integer maxGpuLengthMm) {
        this.maxGpuLengthMm = maxGpuLengthMm;
    }

    public Integer getMaxCoolerHeightMm() {
        return maxCoolerHeightMm;
    }

    public void setMaxCoolerHeightMm(Integer maxCoolerHeightMm) {
        this.maxCoolerHeightMm = maxCoolerHeightMm;
    }

    public String getDriveBays() {
        return driveBays;
    }

    public void setDriveBays(String driveBays) {
        this.driveBays = driveBays;
    }

    public String getSupportedSockets() {
        return supportedSockets;
    }

    public void setSupportedSockets(String supportedSockets) {
        this.supportedSockets = supportedSockets;
    }

    public Integer getCoolerHeightMm() {
        return coolerHeightMm;
    }

    public void setCoolerHeightMm(Integer coolerHeightMm) {
        this.coolerHeightMm = coolerHeightMm;
    }

    public String getDriveType() {
        return driveType;
    }

    public void setDriveType(String driveType) {
        this.driveType = driveType;
    }

    public String getDriveInterface() {
        return driveInterface;
    }

    public void setDriveInterface(String driveInterface) {
        this.driveInterface = driveInterface;
    }

    public String getDriveFormFactor() {
        return driveFormFactor;
    }

    public void setDriveFormFactor(String driveFormFactor) {
        this.driveFormFactor = driveFormFactor;
    }

    public void load(Product product) {
        id = product.getId();
        revision = product.getRevision();
        category = product.getCategory();
        brand = product.getBrand();
        model = product.getModel();
        price = product.getPrice();
        stock = product.getStock();
        switch (category) {
            case CPU:
                Processor processor = (Processor) product;
                socket = processor.getSocket();
                break;
            case MOTHERBOARD:
                Motherboard board = (Motherboard) product;
                socket = board.getSocket();
                memoryType = board.getMemoryType();
                boardFormFactor = board.getFormFactor();
                memorySlots = board.getMemorySlots();
                maxMemoryGb = board.getMaxMemoryGb();
                storageConnections = board.getStorageConnections();
                break;
            case RAM:
                MemoryKit memory = (MemoryKit) product;
                memoryType = memory.getMemoryType();
                capacityGb = memory.getCapacityGb();
                moduleCount = memory.getModuleCount();
                ratedSpeed = memory.getRatedSpeed();
                break;
            case GPU:
                GraphicsCard graphics = (GraphicsCard) product;
                videoMemoryGb = graphics.getVideoMemoryGb();
                lengthMm = graphics.getLengthMm();
                recommendedPsuWatts = graphics.getRecommendedPsuWatts();
                eightPinConnectors = graphics.getEightPinConnectors();
                sixteenPinConnectors = graphics.getSixteenPinConnectors();
                break;
            case PSU:
                PowerSupply power = (PowerSupply) product;
                watts = power.getWatts();
                psuFormFactor = power.getFormFactor();
                eightPinConnectors = power.getEightPinConnectors();
                sixteenPinConnectors = power.getSixteenPinConnectors();
                break;
            case CASE:
                PcCase pcCase = (PcCase) product;
                boardFormFactors = pcCase.getBoardFormFactorsText();
                psuFormFactor = pcCase.getPsuFormFactor();
                maxGpuLengthMm = pcCase.getMaxGpuLengthMm();
                maxCoolerHeightMm = pcCase.getMaxCoolerHeightMm();
                driveBays = pcCase.getDriveBays();
                break;
            case COOLER:
                CpuCooler cooler = (CpuCooler) product;
                supportedSockets = cooler.getSupportedSockets();
                coolerHeightMm = cooler.getHeightMm();
                break;
            case STORAGE:
                StorageDrive drive = (StorageDrive) product;
                driveType = drive.getDriveType();
                capacityGb = drive.getCapacityGb();
                driveInterface = drive.getInterfaceType();
                driveFormFactor = drive.getFormFactor();
                break;
        }
    }

    public Product toProduct() {
        if (category == null) {
            throw new IllegalArgumentException("Choose a product category.");
        }
        switch (category) {
            case CPU:
                return new Processor(id, revision, brand, model, price, stock, socket);
            case MOTHERBOARD:
                return new Motherboard(id, revision, brand, model, price, stock, socket, memoryType,
                        boardFormFactor, memorySlots, maxMemoryGb, storageConnections);
            case RAM:
                return new MemoryKit(id, revision, brand, model, price, stock, memoryType,
                        number(capacityGb, "Kit Capacity"), moduleCount, ratedSpeed);
            case GPU:
                return new GraphicsCard(id, revision, brand, model, price, stock,
                        number(videoMemoryGb, "Video Memory"), number(lengthMm, "Card Length"),
                        number(recommendedPsuWatts, "Recommended PSU Wattage"), number(eightPinConnectors, "8-pin Connectors"),
                        number(sixteenPinConnectors, "16-pin Connectors"));
            case PSU:
                return new PowerSupply(id, revision, brand, model, price, stock, number(watts, "Power"), psuFormFactor,
                        number(eightPinConnectors, "8-pin Connectors"), number(sixteenPinConnectors, "16-pin Connectors"));
            case CASE:
                List<BoardFormFactor> supportedBoards = new ArrayList<>();
                if (boardFormFactors != null && !boardFormFactors.isBlank()) {
                    for (String format : boardFormFactors.split(",", -1)) {
                        supportedBoards.add(BoardFormFactor.fromText(format.strip()));
                    }
                }
                return new PcCase(id, revision, brand, model, price, stock, supportedBoards, psuFormFactor,
                        number(maxGpuLengthMm, "Maximum GPU Length"), maxCoolerHeightMm, driveBays);
            case COOLER:
                return new CpuCooler(id, revision, brand, model, price, stock, supportedSockets,
                        number(coolerHeightMm, "Cooler Height"));
            case STORAGE:
                return new StorageDrive(id, revision, brand, model, price, stock, driveType,
                        number(capacityGb, "Drive Capacity"), driveInterface, driveFormFactor);
            default:
                throw new IllegalArgumentException("Unknown product category.");
        }
    }

    private int number(Integer value, String label) {
        if (value == null) {
            throw new IllegalArgumentException(label + " is required.");
        }
        return value;
    }
}
