package com.example.mes.production;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ProductionRepository {

    private final JdbcTemplate jdbcTemplate;

    public ProductionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // 작업지시 상태를 잠가서 동시에 두 번 실적이 등록되는 것을 막는다
    public String lockStatus(int workOrderId) {
        String sql = "SELECT status FROM work_order WITH (UPDLOCK, ROWLOCK) WHERE id = ?";
        return jdbcTemplate.queryForObject(sql, String.class, workOrderId);
    }

    public List<MaterialUsage> findPlannedUsage(int workOrderId, BigDecimal actualQty) {
        String sql = """
                SELECT b.material_id, b.qty_per_unit * ? AS used_qty
                FROM work_order w
                JOIN bom b ON b.product_code = w.product_code
                WHERE w.id = ?
                ORDER BY b.material_id
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new MaterialUsage(
                rs.getInt("material_id"),
                rs.getBigDecimal("used_qty")
        ), actualQty, workOrderId);
    }

    // 재고가 충분할 때만 차감한다. 반환값 0이면 재고 부족
    public int deductStock(int materialId, BigDecimal usedQty) {
        String sql = "UPDATE material SET stock_qty = stock_qty - ? WHERE id = ? AND stock_qty >= ?";
        return jdbcTemplate.update(sql, usedQty, materialId, usedQty);
    }

    public int countLotsOfDay(String lotPattern) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM production_result WHERE lot_no LIKE ?", Integer.class, lotPattern);
        return count == null ? 0 : count;
    }

    public void insertResult(int workOrderId, String lotNo, BigDecimal actualQty) {
        String sql = "INSERT INTO production_result (work_order_id, lot_no, actual_qty) VALUES (?, ?, ?)";
        jdbcTemplate.update(sql, workOrderId, lotNo, actualQty);
    }

    public void insertLotUsage(String lotNo, int materialId, BigDecimal usedQty) {
        String sql = "INSERT INTO lot_material_usage (lot_no, material_id, used_qty) VALUES (?, ?, ?)";
        jdbcTemplate.update(sql, lotNo, materialId, usedQty);
    }

    public void markDone(int workOrderId) {
        jdbcTemplate.update("UPDATE work_order SET status = 'DONE' WHERE id = ?", workOrderId);
    }
}