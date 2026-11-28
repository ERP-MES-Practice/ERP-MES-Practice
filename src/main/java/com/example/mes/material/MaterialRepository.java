package com.example.mes.material;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class MaterialRepository {

    private final JdbcTemplate jdbc;

    public MaterialRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 모든 원료를 코드 순서대로 조회합니다. */
    public List<Material> findAll() {
        String sql = """
                SELECT id, code, name, stock_qty, unit
                FROM material
                ORDER BY code
                """;
        return jdbc.query(sql, (rs, rowNum) -> new Material(
                rs.getInt("id"),
                rs.getString("code"),
                rs.getString("name"),
                rs.getBigDecimal("stock_qty"),
                rs.getString("unit")
        ));
    }
}
