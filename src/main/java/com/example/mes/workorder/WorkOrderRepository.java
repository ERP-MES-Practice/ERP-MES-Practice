package com.example.mes.workorder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class WorkOrderRepository {

    private final JdbcTemplate jdbcTemplate;

    public WorkOrderRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<WorkOrder> findAll() {
        String sql = """
                SELECT id, product_code, plan_qty, status, created_at
                FROM work_order
                ORDER BY id DESC
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new WorkOrder(
                rs.getInt("id"),
                rs.getString("product_code"),
                rs.getBigDecimal("plan_qty"),
                rs.getString("status"),
                rs.getObject("created_at", LocalDateTime.class)
        ));
    }

    public void insert(String productCode, BigDecimal planQty) {
        String sql = """
                INSERT INTO work_order (product_code, plan_qty)
                VALUES (?, ?)
                """;
        jdbcTemplate.update(sql, productCode, planQty);
    }

    public boolean existsProduct(String productCode) {
        String sql = "SELECT COUNT(*) FROM product WHERE code = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, productCode);
        return count != null && count > 0;
    }
    public List<RequiredMaterial> findRequiredMaterials(int workOrderId) {
        String sql = """
            SELECT m.code, m.name, m.unit, m.stock_qty, b.qty_per_unit,
                   b.qty_per_unit * w.plan_qty AS required_qty
            FROM work_order w
            JOIN bom b ON b.product_code = w.product_code
            JOIN material m ON m.id = b.material_id
            WHERE w.id = ?
            ORDER BY m.code
            """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new RequiredMaterial(
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("unit"),
                rs.getBigDecimal("stock_qty"),
                rs.getBigDecimal("qty_per_unit"),
                rs.getBigDecimal("required_qty")
        ), workOrderId);
    }



}