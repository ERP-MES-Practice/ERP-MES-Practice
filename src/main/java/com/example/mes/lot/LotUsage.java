package com.example.mes.lot;

import java.math.BigDecimal;

public record LotUsage(
        String materialCode,
        String materialName,
        String unit,
        BigDecimal usedQty
) {
}