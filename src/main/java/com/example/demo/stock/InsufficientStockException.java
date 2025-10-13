package com.example.demo.stock;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String message) { super(message); }
}