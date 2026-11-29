# 생산 관리 미니 MES

원료 재고, 작업지시, 생산 실적, LOT 추적을 다루는 생산 관리 실습 프로젝트입니다.
SQL Server와 Spring Boot로 만들었고, 원료 차감과 실적 등록을 하나의 트랜잭션으로 묶었습니다.

## 기술 스택

- Java 21, Spring Boot 4.1.3, Gradle (Groovy)
- Spring JDBC (JdbcTemplate), Thymeleaf, Validation, Lombok
- SQL Server 2025 Developer, mssql-jdbc
- JUnit 5, AssertJ (`@SpringBootTest`)

## 주요 기능

| 기능 | 설명 |
| --- | --- |
| 원료 재고 조회 | 원료별 재고를 보여주고, 재고 100 미만은 부족으로 표시 |
| 작업지시 관리 | 제품과 계획 수량으로 작업지시 등록, 제품의 BOM 기준 필요 원료 표시 |
| 실적 등록 | 실제 생산 수량을 입력하면 BOM 기준으로 원료를 차감하고 LOT 번호 발급 |
| LOT 추적 | LOT 번호로 생산 정보와 사용된 원료 내역 조회 |

### 실적 등록 흐름

1. 작업지시의 상태가 `CREATED`인지 확인하고 행을 잠급니다 (`UPDLOCK`, `ROWLOCK`).
2. BOM에 따라 원료별 사용량(`qty_per_unit × 실적 수량`)을 계산합니다.
3. 원료 재고를 조건부 `UPDATE`로 차감합니다 (`stock_qty >= 사용량`일 때만 성공).
4. 하나라도 부족하면 예외를 던지고 전체를 롤백합니다.
5. LOT 번호(`LOT-yyyyMMdd-NNN`)를 발급하고 실적과 LOT별 원료 사용 내역을 저장합니다.
6. 작업지시 상태를 `DONE`으로 바꿉니다.

## 설계 이유

### 트랜잭션으로 차감과 실적 저장을 묶은 이유
원료 차감, 실적 저장, LOT 사용 내역 저장, 작업지시 상태 변경은 하나의 작업이어야 합니다.
중간에 하나라도 실패하면 재고만 줄고 실적은 없는 상태가 생기므로 `@Transactional`로 묶고, 예외가 나면 전부 되돌립니다.

### 조건부 UPDATE로 재고를 차감한 이유
재고를 먼저 `SELECT`해서 확인한 뒤 `UPDATE`하면, 두 요청이 동시에 들어올 때 둘 다 확인을 통과해 재고가 음수가 될 수 있습니다.
그래서 `UPDATE material SET stock_qty = stock_qty - ? WHERE id = ? AND stock_qty >= ?` 한 문장으로 확인과 차감을 동시에 처리했습니다.
반영된 행이 0이면 재고 부족으로 보고 예외를 던집니다.

### 작업지시 행을 잠근 이유
같은 작업지시에 실적이 동시에 두 번 등록되면 원료가 두 번 차감됩니다.
`UPDLOCK, ROWLOCK`으로 작업지시 행을 잠가 상태 확인부터 `DONE` 변경까지 다른 요청이 끼어들지 못하도록 했습니다.

### JPA 대신 JdbcTemplate을 쓴 이유
이번 프로젝트의 목적은 SQL과 트랜잭션, 락의 동작을 직접 확인하는 것입니다.
ORM이 쿼리를 감추면 조건부 UPDATE나 락 힌트가 실제로 어떻게 실행되는지 보기 어려워서 JdbcTemplate으로 SQL을 직접 작성했습니다.

## 프로젝트 구조

```
src/main/java/com/example/mes
├── material     원료 재고 조회
├── workorder    작업지시 등록과 조회, 필요 원료 계산
├── production   실적 등록 (차감, LOT 발급, 상태 변경)
└── lot          LOT 추적
src/main/resources
├── application.yaml        공통 설정 (기본 프로필: local)
└── db
    ├── schema.sql          테이블 생성
    └── sample-data.sql     샘플 데이터
src/test/java/com/example/mes/production
└── ProductionServiceTest.java
```

## ERD

```mermaid
erDiagram
    PRODUCT ||--o{ WORK_ORDER : "생산"
    PRODUCT ||--o{ BOM : "구성"
    MATERIAL ||--o{ BOM : "사용"
    WORK_ORDER ||--o{ PRODUCTION_RESULT : "실적"
    PRODUCTION_RESULT ||--o{ LOT_MATERIAL_USAGE : "LOT별 사용"
    MATERIAL ||--o{ LOT_MATERIAL_USAGE : "원료"

    PRODUCT {
        varchar code PK
        varchar name
    }
    MATERIAL {
        int id PK
        varchar code
        varchar name
        decimal stock_qty
        varchar unit
    }
    BOM {
        varchar product_code PK, FK
        int material_id PK, FK
        decimal qty_per_unit
    }
    WORK_ORDER {
        int id PK
        varchar product_code FK
        decimal plan_qty
        varchar status
        datetime2 created_at
    }
    PRODUCTION_RESULT {
        int id PK
        int work_order_id FK
        varchar lot_no UK
        decimal actual_qty
        datetime2 created_at
    }
    LOT_MATERIAL_USAGE {
        varchar lot_no PK, FK
        int material_id PK, FK
        decimal used_qty
    }
```

## 실행 방법

### 1. 데이터베이스 준비

SSMS에서 아래 순서로 실행합니다.

1. `src/main/resources/db/schema.sql`로 `practice_mes` 테이블 6개를 생성합니다.
2. `src/main/resources/db/sample-data.sql`로 샘플 데이터를 넣습니다.
3. 테스트용으로 `practice_mes_test` 데이터베이스를 만들고, 같은 스크립트를 한 번 더 실행합니다.
4. `mes_app` 로그인을 만들고 두 데이터베이스에 `db_owner` 권한을 줍니다.

### 2. 비밀번호 설정

비밀번호는 Git에 올리지 않습니다. `src/main/resources/application-local.yaml`을 만들어 아래 내용을 넣습니다.

```yaml
spring:
  datasource:
    password: <mes_app 비밀번호>
```

`application-local.yaml`은 `.gitignore`에 포함되어야 합니다.

> 처음에는 이슈에 적은 대로 `MSSQL_PASSWORD` 환경 변수로 비밀번호를 넘기려 했습니다.
> 하지만 환경 변수 값이 애플리케이션에 제대로 전달되지 않아 로그인에 실패했고(트러블 슈팅 4번), 프로필 파일 방식으로 바꿨습니다.
> 이 방식은 비밀번호가 Git에 올라가지 않도록 파일을 `.gitignore`로 제외하는 것이 핵심입니다.

### 3. 실행과 테스트

```bash
./gradlew bootRun     # 애플리케이션 실행 (http://localhost:8080)
./gradlew test        # 테스트 실행
```

## 테스트

테스트는 `practice_mes_test` 데이터베이스에서 실행되며, `test` 프로필(`application-test.yaml`)이 연결 주소를 바꿉니다.
각 테스트 전에 재고와 실적 데이터를 초기 상태로 되돌립니다.

| 테스트 | 검증 내용 | 결과 |
| --- | --- | --- |
| 재고가_충분하면_차감되고_LOT가_발급된다 | 원료 재고 470 / 250 / 180, 작업지시 `DONE` | 통과 |
| 재고가_부족하면_예외가_나고_다른_원료_재고도_롤백된다 | 재고 부족 시 `InsufficientStockException`, 다른 원료 재고와 실적 건수 변화 없음 | 통과 |
| 같은_작업지시에_실적을_두_번_등록하면_예외가_난다 | 두 번째 등록은 `IllegalStateException`, 재고는 한 번만 차감 | 통과 |

## 트러블 슈팅

### 1. SSMS 연결 실패 (오류 40, 53)

- **원인**: SQL Server 서비스가 꺼져 있거나 TCP/IP 프로토콜이 비활성화되어 있었습니다.
- **해결**: SQL Server 구성 관리자에서 서비스를 시작하고 TCP/IP를 사용하도록 설정했습니다. 접속 주소는 `localhost,1433`으로 맞췄습니다.

### 2. SSL 인증서 오류로 연결 거부

- **원인**: 개발용 인증서를 신뢰하지 않아 JDBC 연결이 막혔습니다.
- **해결**: JDBC URL에 `encrypt=true;trustServerCertificate=true`를 추가했습니다.

### 3. `ClassNotFoundException: SQLServerDriver`

- **원인**: JDBC 드라이버 의존성이 없었습니다.
- **해결**: `build.gradle`에 `runtimeOnly 'com.microsoft.sqlserver:mssql-jdbc'`를 추가했습니다.

### 4. `sa` 로그인 실패 (오류 18456)

- **원인**: 환경 변수로 넘긴 비밀번호가 제대로 적용되지 않았고, 설정 파일에 `sa` 계정이 남아 있었습니다.
- **해결**: 관리용 `sa` 대신 애플리케이션 전용 로그인 `mes_app`을 만들었습니다. 비밀번호는 `application-local.yaml`로 분리했습니다.

### 5. 테스트 DB에서 로그인 실패

- **원인**: `practice_mes_test`에 `mes_app` 사용자가 없었습니다.
- **해결**: 테스트 DB를 만들고 `mes_app` 사용자를 연결한 뒤 `db_owner` 권한을 주었습니다.

### 6. `Invalid object name 'material'` (오류 208)

- **원인**: 테스트 DB에 테이블이 없었습니다. 스키마 스크립트를 한 번도 실행하지 않은 상태였습니다.
- **해결**: `schema.sql`과 `sample-data.sql`을 테스트 DB에 실행했습니다.

### 7. 외래키 오류 (작업지시 등록 시)

- **원인**: 작업지시의 제품 코드 `WH-100`이 `product` 테이블에 없었습니다.
- **해결**: 작업지시 등록 전에 제품 존재 여부를 검사하고, 없으면 화면에 안내 메시지를 띄우도록 했습니다. 테스트 DB에도 제품을 넣었습니다.

### 8. BOM이 비어 보여서 필요 원료가 표시되지 않음

- **원인**: BOM의 제품 코드가 `P100`으로 되어 있어서 `WH-100`과 맞지 않았습니다. 테스트 DB에는 `WH-100` 행이 아예 없었습니다.
- **해결**: BOM 제품 코드를 `WH-100`으로 맞추고, 테스트 DB에도 같은 행을 넣었습니다.
- **후속 조치**: BOM이 없는 제품으로 실적을 등록하면 원료를 하나도 차감하지 않고 성공 처리되던 문제가 있었습니다. 이제 실적 등록 전에 BOM 존재 여부를 검사하여 예외를 던집니다.

### 9. 테스트 실패 (재고가 차감되지 않음, 예외가 없음)

- **원인**: 원료 사용 목록이 비어 있어서 차감 반복문이 실행되지 않았고, 예외도 발생하지 않았습니다.
- **해결**: 테스트 DB의 BOM 행을 채운 뒤 재실행해 3개 테스트가 모두 통과했습니다. 또한 빈 BOM을 막는 검사를 서비스에 추가했습니다.

### 10. 테스트 파일 위치 오류

- **원인**: 테스트 클래스를 `src/main/java`에 두어서 JUnit과 AssertJ를 찾지 못했습니다.
- **해결**: `src/test/java/com/example/mes/production/`으로 옮겼습니다.

### 11. IntelliSense 오류가 실제 쿼리와 다르게 표시됨

- **원인**: SSMS의 IntelliSense가 예전 스키마 정보를 캐시하고 있었습니다.
- **해결**: 쿼리 창에서 `Ctrl+Shift+R`로 캐시를 새로 고쳤습니다. 쿼리 실행 결과가 정상이면 오류 목록은 무시해도 됩니다.

## 미구현 범위

이 프로젝트는 생산 관리의 핵심 흐름(재고, 작업지시, 실적, LOT 추적)만 다룹니다. 아래 항목은 실제 현장에는 필요하지만 이번 범위에서는 빼 두었습니다.

- 설비 연동: PLC나 바코드 리더에서 생산 수량을 자동으로 받는 기능
- 품질 검사: 불량 등록, 검사 기준, 불량 LOT 격리
- 로그인과 권한: 작업자와 관리자의 역할 구분, 실적 수정 이력
- 다공정 작업: 작업지시 하나를 여러 공정으로 나누고 공정별 실적을 관리하는 기능
- 원료 입고와 재고 이력: 입고, 출고, 재고 조정 기록
- LOT 번호 동시성: 현재는 `COUNT(*)`로 순번을 매기므로 같은 날 동시 등록에 취약합니다. 시퀀스나 별도 채번 테이블로 바꾸는 것이 과제입니다.

## 알려진 한계

- LOT 번호는 `COUNT(*)`로 순번을 매기므로, 같은 날 동시에 두 실적이 등록되면 번호가 충돌할 수 있습니다. `lot_no`에 `UNIQUE` 제약이 있어 중복 저장은 막히지만 예외가 날 수 있습니다.
- 재고 부족 기준(100)은 화면 표시용으로 하드코딩되어 있습니다.
