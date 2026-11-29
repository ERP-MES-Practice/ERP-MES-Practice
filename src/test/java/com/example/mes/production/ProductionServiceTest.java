package com.example.mes.production;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles({"local", "test"})
class ProductionServiceTest {

    @Autowired
    private ProductionService productionService;

    @Autowired
    private JdbcTemplate jdbc;

    private int workOrderId;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM lot_material_usage");
        jdbc.update("DELETE FROM production_result");
        jdbc.update("UPDATE material SET stock_qty = 500 WHERE code = 'M001'");
        jdbc.update("UPDATE material SET stock_qty = 300 WHERE code = 'M002'");
        jdbc.update("UPDATE material SET stock_qty = 200 WHERE code = 'M003'");
        jdbc.update("INSERT INTO work_order (product_code, plan_qty) VALUES ('WH-100', 100)");
        workOrderId = jdbc.queryForObject("SELECT MAX(id) FROM work_order", Integer.class);
    }

    @Test
    void 재고가_충분하면_차감되고_LOT가_발급된다() {
        String lotNo = productionService.registerResult(workOrderId, new BigDecimal("100"));

        assertThat(lotNo).startsWith("LOT-");
        assertThat(stock("M001")).isEqualByComparingTo("470");
        assertThat(stock("M002")).isEqualByComparingTo("250");
        assertThat(stock("M003")).isEqualByComparingTo("180");
        assertThat(status()).isEqualTo("DONE");
    }

    @Test
    void 재고가_부족하면_예외가_나고_다른_원료_재고도_롤백된다() {
        jdbc.update("UPDATE material SET stock_qty = 10 WHERE code = 'M002'");

        assertThatThrownBy(() -> productionService.registerResult(workOrderId, new BigDecimal("100")))
                .isInstanceOf(InsufficientStockException.class);

        assertThat(stock("M001")).isEqualByComparingTo("500");
        assertThat(stock("M002")).isEqualByComparingTo("10");
        assertThat(stock("M003")).isEqualByComparingTo("200");
        assertThat(resultCount()).isZero();
        assertThat(status()).isEqualTo("CREATED");
    }

    @Test
    void 같은_작업지시에_실적을_두_번_등록하면_예외가_난다() {
        productionService.registerResult(workOrderId, new BigDecimal("100"));

        assertThatThrownBy(() -> productionService.registerResult(workOrderId, new BigDecimal("100")))
                .isInstanceOf(IllegalStateException.class);

        assertThat(stock("M001")).isEqualByComparingTo("470");
        assertThat(resultCount()).isEqualTo(1);
    }

    private BigDecimal stock(String code) {
        return jdbc.queryForObject("SELECT stock_qty FROM material WHERE code = ?", BigDecimal.class, code);
    }

    private String status() {
        return jdbc.queryForObject("SELECT status FROM work_order WHERE id = ?", String.class, workOrderId);
    }

    private int resultCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM production_result", Integer.class);
    }
}