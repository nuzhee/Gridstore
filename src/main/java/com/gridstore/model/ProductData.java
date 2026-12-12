package com.gridstore.model;

import java.math.BigDecimal;

public class ProductData {
    private int id;
    private String brand;
    private String model;
    private BigDecimal price;
    private int stock;
    private long revision;

    public ProductData() {}

    public int getId() {return id;}
    public void setId(int id) {this.id = id;}

    public String getBrand() {return brand;}
    public void setBrand(String brand) {this.brand = brand;}

    public String getModel() {return model;}
    public void setModel(String model) {this.model = model;}

    public BigDecimal getPrice() {return price;}
    public void setPrice(BigDecimal price) {this.price = price;}

    public int getStock() {return stock;}
    public void setStock(int stock) {this.stock = stock;}

    public long getRevision() {return revision;}
    public void setRevision(long revision) {this.revision = revision;}

}