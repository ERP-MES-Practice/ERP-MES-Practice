package com.example.mes.workorder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record WorkOrder(
        int id,
        String productCode,
        BigDecimal planQty,
        String status,
        LocalDateTime createdAt
) {
}