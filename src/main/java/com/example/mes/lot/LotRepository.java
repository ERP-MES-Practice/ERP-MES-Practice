package com.example.mes.lot;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class LotRepository {

    private final JdbcTemplate jdbcTemplate;

    public LotRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // 존재하지 않는 LOT이면 빈 리스트가 나온다
    public List<LotHeader> findHeader(String lotNo) {
        String sql = """
                SELECT p.lot_no, p.work_order_id, w.product_code, p.actual_qty, p.created_at
                FROM production_result p
                JOIN work_order w ON w.id = p.work_order_id
                WHERE p.lot_no = ?
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new LotHeader(
                rs.getString("lot_no"),
                rs.getInt("work_order_id"),
                rs.getString("product_code"),
                rs.getBigDecimal("actual_qty"),
                rs.getObject("created_at", LocalDateTime.class)
        ), lotNo);
    }

    public List<LotUsage> findUsages(String lotNo) {
        String sql = """
                SELECT m.code, m.name, m.unit, u.used_qty
                FROM lot_material_usage u
                JOIN material m ON m.id = u.material_id
                WHERE u.lot_no = ?
                ORDER BY m.code
                """;
        return jdbcTemplate.query(sql, (rs, rowNum) -> new LotUsage(
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("unit"),
                rs.getBigDecimal("used_qty")
        ), lotNo);
    }
}