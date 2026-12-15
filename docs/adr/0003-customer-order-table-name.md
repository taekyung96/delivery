# 0003. 주문 테이블 이름 `customer_order`

- 상태: 확정
- 날짜: 2026-12-15

## 배경

테이블명은 단수형으로 짓는 규칙이 있다. 주문 테이블을 단수형으로 지으면 `order`인데, `order`는 SQL 예약어(`ORDER BY`처럼 문법에 쓰이는 단어)라 그대로 쓰면 쿼리에서 오류가 난다.

## 선택지

| 선택지               | 판단                                         |
| -------------------- | -------------------------------------------- |
| `orders`             | 흔한 이름이지만 단수형 규칙의 예외가 생김    |
| **`customer_order`** | 단수형 규칙을 지키고 예약어 문제도 없음      |
| `"order"` (따옴표)   | 모든 쿼리·매핑에 따옴표가 필요해 실수가 잦음 |

## 결정

- 주문 테이블은 `customer_order`로 한다.
- Entity 클래스는 `OrderEntity`로 하고 `@Table(name = "customer_order")`로 매핑한다.
- `order_item`, `order_no`, `order_id`처럼 예약어가 아닌 이름은 그대로 쓴다.

## 결과

- 규칙 위치: `.claude/rules/db.md` — 이름, `.claude/rules/backend.md` — Entity
