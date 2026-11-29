package com.example.mes.lot;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LotHeader(
        String lotNo,
        int workOrderId,
        String productCode,
        BigDecimal actualQty,
        LocalDateTime createdAt
) {
}