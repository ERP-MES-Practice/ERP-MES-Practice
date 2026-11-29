package com.example.mes.material;

import java.math.BigDecimal;

/**
 * 원료 한 건을 나타내는 객체입니다.
 * material 테이블의 한 행과 1:1로 대응합니다.
 */
public record Material(
        int id,
        String code,
        String name,
        BigDecimal stockQty,
        String unit
) {

    /** 재고가 기준값(100)보다 적으면 true를 반환합니다. 화면에서 강조 표시에 사용합니다. */
    public boolean lowStock() {
        return stockQty.compareTo(new BigDecimal("100")) < 0;
    }
}
