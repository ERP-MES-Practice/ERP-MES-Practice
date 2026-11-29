package com.example.mes.production;

import java.math.BigDecimal;

public record MaterialUsage(int materialId, BigDecimal usedQty) {
}