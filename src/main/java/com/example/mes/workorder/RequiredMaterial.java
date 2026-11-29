package com.example.mes.workorder;

import java.math.BigDecimal;

public record RequiredMaterial(
        String materialCode,
        String materialName,
        String unit,
        BigDecimal stockQty,
        BigDecimal qtyPerUnit,
        BigDecimal requiredQty
) {
    public boolean shortage() {
        return stockQty.compareTo(requiredQty) < 0;
    }
}