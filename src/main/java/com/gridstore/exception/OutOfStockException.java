package com.gridstore.exception;

public class OutOfStockException extends RuntimeException {
    public OutOfStockException(String productName, int requested, int available) {
        super("Not enough stock for " + productName + ". Requested " + requested + ", available " + available + ".");
    }
}
