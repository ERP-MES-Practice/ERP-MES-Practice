package com.example.mes.production;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(int materialId) {
        super("재고가 부족합니다. 원료 ID: " + materialId);
    }
}