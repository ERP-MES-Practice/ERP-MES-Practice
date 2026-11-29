package com.example.mes.production;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductionService {

    private final ProductionRepository repository;

    public ProductionService(ProductionRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public String registerResult(int workOrderId, BigDecimal actualQty) {
        String status = repository.lockStatus(workOrderId);
        if (!"CREATED".equals(status)) {
            throw new IllegalStateException("실적을 등록할 수 없는 작업지시 상태입니다: " + status);
        }

        List<MaterialUsage> usages = repository.findPlannedUsage(workOrderId, actualQty);
        if (usages.isEmpty()) {
            throw new IllegalStateException("BOM이 없는 제품이라 실적을 등록할 수 없습니다. 작업지시 ID: " + workOrderId);
        }
        for (MaterialUsage usage : usages) {
            if (repository.deductStock(usage.materialId(), usage.usedQty()) == 0) {
                throw new InsufficientStockException(usage.materialId());
            }
        }

        String lotNo = nextLotNo();
        repository.insertResult(workOrderId, lotNo, actualQty);
        for (MaterialUsage usage : usages) {
            repository.insertLotUsage(lotNo, usage.materialId(), usage.usedQty());
        }
        repository.markDone(workOrderId);
        return lotNo;
    }

    private String nextLotNo() {
        String prefix = "LOT-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-";
        int seq = repository.countLotsOfDay(prefix + "%") + 1;
        return prefix + String.format("%03d", seq);
    }
}