-- 샘플 데이터 (schema.sql 실행 후 한 번만 실행)

INSERT INTO material (code, name, stock_qty, unit) VALUES
('M001', N'이산화티타늄', 500, 'kg'),
('M002', N'아크릴 수지',  300, 'kg'),
('M003', N'용제',         200, 'L');

INSERT INTO product (code, name, color_code) VALUES
('P100', N'외벽용 흰색 페인트', 'WH-100');

-- 제품 1단위당 필요한 원료량
INSERT INTO bom (product_code, material_id, qty_per_unit) VALUES
('P100', 1, 0.30),
('P100', 2, 0.50),
('P100', 3, 0.20);
