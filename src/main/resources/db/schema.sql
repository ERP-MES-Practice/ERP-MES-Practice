-- 생산 관리 미니 MES 테이블 생성 스크립트 (SQL Server)
-- 실행 전 practice_mes 데이터베이스를 선택하세요.

CREATE TABLE material (
    id        INT IDENTITY(1,1) PRIMARY KEY,
    code      VARCHAR(20)   NOT NULL UNIQUE,
    name      NVARCHAR(100) NOT NULL,
    stock_qty DECIMAL(12,2) NOT NULL DEFAULT 0,
    unit      VARCHAR(10)   NOT NULL
);

CREATE TABLE product (
    code       VARCHAR(20)   PRIMARY KEY,
    name       NVARCHAR(100) NOT NULL,
    color_code VARCHAR(10)   NULL
);

CREATE TABLE bom (
    product_code VARCHAR(20)   NOT NULL REFERENCES product(code),
    material_id  INT           NOT NULL REFERENCES material(id),
    qty_per_unit DECIMAL(12,4) NOT NULL,
    PRIMARY KEY (product_code, material_id)
);

CREATE TABLE work_order (
    id           INT IDENTITY(1,1) PRIMARY KEY,
    product_code VARCHAR(20)   NOT NULL REFERENCES product(code),
    plan_qty     DECIMAL(12,2) NOT NULL,
    status       VARCHAR(20)   NOT NULL DEFAULT 'CREATED',
    created_at   DATETIME2     NOT NULL DEFAULT SYSDATETIME()
);

CREATE TABLE production_result (
    id            INT IDENTITY(1,1) PRIMARY KEY,
    work_order_id INT           NOT NULL REFERENCES work_order(id),
    lot_no        VARCHAR(30)   NOT NULL UNIQUE,
    actual_qty    DECIMAL(12,2) NOT NULL,
    created_at    DATETIME2     NOT NULL DEFAULT SYSDATETIME()
);

CREATE TABLE lot_material_usage (
    lot_no      VARCHAR(30)   NOT NULL REFERENCES production_result(lot_no),
    material_id INT           NOT NULL REFERENCES material(id),
    used_qty    DECIMAL(12,4) NOT NULL,
    PRIMARY KEY (lot_no, material_id)
);
