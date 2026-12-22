# 사장님 주문 접수 보드 계획 — 수락·거절·조리 완료, 실시간 알림, 상세, 첫 사용 안내

**상태:** 설계 판단 확정(2026-12-22 사용자 승인). §2 시안도 승인됨. 구현은 Sonnet 5.6.
**대상:** `/owner`(보드), `/owner/orders/{orderId}`(모바일 상세). 기획서 §9 2단계.
**기준 ADR:** 0005(코드값), 0007(다중 WAS), 0010(암호화), 0021(멱등 키), 0022(SSE).
**확인한 시안:** `OwnerOrders`·`OwnerOrdersDetailPanel`·`OwnerAccept`·`OwnerReject`·`OwnerOnboarding.dc.html`, 모바일 `OwnerMobileOrders`·`OwnerMobileOrderDetail`·`OwnerMobileAccept`·`OwnerMobileReject`·`OwnerMobileOnboarding.dc.html`, 메모 `oOrderRule`·`oAcceptRule`·`oOnbRule`·`oPcRule`·`sMotion`.

## 0. 용어

| 용어 | 한 줄 뜻 | 여기서 쓰는 곳 |
| --- | --- | --- |
| SSE | 서버가 연결 하나를 열어 두고 화면으로 계속 알림을 보내는 방식 | 새 주문을 새로 고침 없이 표시 |
| `LISTEN/NOTIFY` | PostgreSQL에 내장된 알림 기능. 한 서버가 보내면 듣고 있는 모든 서버가 받는다 | WAS가 여러 대여도 모든 사장님 화면에 전달 |
| 낙관적 락 | 저장할 때 버전 번호를 비교해, 그사이 남이 바꿨으면 실패시키는 방식(`@Version`) | 수락과 취소가 겹칠 때 하나만 성공 |

## 1. 설계 판단

| # | 질문 | 결정 | 이유 |
| --- | --- | --- | --- |
| D1 | 수락 뒤 상태 | `PAID → COOKING`으로 바로 간다. `ACCEPTED`는 쓰지 않고 수락 시각만 `accepted_at`에 남긴다. 기획서 §6 상태 그림도 고친다 | 시안에 "조리 시작" 버튼이 없어 `ACCEPTED → COOKING`을 일으킬 동작이 없다 |
| D2 | 조리 중 "주문 취소" 버튼 (상세 패널 시안에만 있음) | 이번에는 넣지 않고 결제 연동 때 환불과 함께 만든다 | 환불 없이 취소만 되면 안 된다. 확인 대화상자 시안도 없다 |
| D3 | 로컬 샘플 주문 | 따로 만들지 않고 "테스트 주문 보내기"로 대신한다 | 버튼으로 신규·조리 중·완료·거절을 모두 만들 수 있다 |
| D4 | 거절과 환불 | 이번에는 `CANCELED`로 바꾸기만 한다. 결제 연동 때 테스트 주문을 뺀 거절에 환불을 붙인다. **환불을 붙이기 전에는 손님 결제를 열지 않는다** | 화면 문구가 "자동 전액 환불"을 약속한다 |
| D5 | 테스트 주문 | `test_order_yn = 'Y'`, `user_id`는 사장님 본인, 메뉴는 판매 중인 첫 메뉴 1개, 요청 사항 "테스트 주문이에요". 판매 중인 메뉴가 없으면 400 | 매출·환불에서 빼려면 표시가 필요하다 |
| D6 | 지난번 조리 시간 | 가게의 가장 최근 수락 주문에서 읽는다. 없으면 30분. 가게 컬럼은 추가하지 않는다 | 주문에 이미 있는 값이다 |
| D7 | 목록 조회 | 신규·조리 중은 전부, 완료는 오늘(한국 시간) 최근 50건. JPA + 메뉴 fetch join | 상태로만 거르는 단순 조회이고 암호화 컬럼 변환을 그대로 쓴다. 기획서의 MyBatis는 검색 필터가 생길 때 쓴다 |
| D8 | 이벤트를 받은 화면 | 내용을 조립하지 않고 보드를 다시 조회한다 | 놓친 이벤트·순서 문제가 없다 |
| D9 | 이벤트 발송 시점 | 상태 변경과 **같은 트랜잭션에서** `pg_notify`를 부른다. ADR 0022의 `AFTER_COMMIT` 리스너는 만들지 않는다 | PostgreSQL이 커밋된 뒤에만 전달하고 롤백되면 버린다. 결과는 같고 "커밋됐는데 알림만 빠지는" 틈이 없다 |
| D10 | 첫 사용 안내 조건 | (가게 없음 · 메뉴 없음 · 영업 꺼짐) 중 하나이고 **주문이 한 건도 없을 때만** 안내를 보인다 | 영업을 마감한 가게가 진행 중 주문을 못 보는 일을 막는다 |
| D11 | 주소·연락처 | 연락처는 항상 가린다. 주소는 신규·조리 중만 전체, 끝난 주문은 가린다 | backend.md 암호화 규칙 |
| D12 | PC 본문 폭 | 최대 1440px, 3칸 유지 | `oPcRule`이 이 작업에서 정하도록 남겨 둠 |
| D13 | 상태 라벨 | 서버가 `statusLabel`로 준다 ("조리 완료"·"거절됨"·"취소됨"). 색은 `OrderStatusBadge` 한 곳 | 같은 `CANCELED`도 취소 주체에 따라 문구가 다르다 |

D1·D9는 ADR 0023에 남겼다.

## 2. 추가한 시안 (2026-12-22, 사용자 승인)

| 상태 | 태블릿 | 모바일 |
| --- | --- | --- |
| 알림음 꺼짐 | `OwnerOrdersSoundOff` | `OwnerMobileOrdersSoundOff` |
| 주문 없음 | `OwnerOrdersEmpty` | `OwnerMobileOrdersEmpty` |
| 연결 끊김 | `OwnerOrdersReconnecting` | `OwnerMobileOrdersReconnecting` |
| 상세 — 신규 | `OwnerOrdersDetailNew` | `OwnerMobileOrderDetailNew` |
| 상세 — 조리 완료 | `OwnerOrdersDetailDone` | `OwnerMobileOrderDetailDone` |
| 상세 — 거절됨 | `OwnerOrdersDetailRejected` | `OwnerMobileOrderDetailRejected` |

- 규칙 메모는 캔버스의 `oStatesRule`. 알림음 꺼짐과 연결 끊김이 겹치면 연결 끊김만 보인다.
- `OwnerOrdersDetailPanel`(조리 중)에서 "주문 취소"를 뺐다(D2).

## 3. DB — `V10__order_accept_and_test.sql`

```sql
ALTER TABLE tb_order ADD COLUMN paid_at timestamptz;
ALTER TABLE tb_order ADD COLUMN accepted_at timestamptz;
ALTER TABLE tb_order ADD COLUMN completed_at timestamptz;
ALTER TABLE tb_order ADD COLUMN expected_cook_minutes integer;
ALTER TABLE tb_order ADD COLUMN test_order_yn char(1) NOT NULL DEFAULT 'N';
ALTER TABLE tb_order ADD CONSTRAINT tb_order_test_order_yn_ck CHECK (test_order_yn IN ('Y', 'N'));
ALTER TABLE tb_order ADD CONSTRAINT tb_order_expected_cook_minutes_ck
    CHECK (expected_cook_minutes BETWEEN 10 AND 60);
DROP INDEX idx_tb_order_store_id;
CREATE INDEX idx_tb_order_store_id_order_status ON tb_order (store_id, order_status);

COMMENT ON COLUMN tb_order.paid_at IS '결제 완료 일시 — 사장님 화면의 접수 시각·대기 시간 기준. 결제 전이면 NULL';
COMMENT ON COLUMN tb_order.accepted_at IS '가게 수락 일시 — 조리 시작 시각과 같다. 수락 전이면 NULL';
COMMENT ON COLUMN tb_order.completed_at IS '조리 완료 일시 — 완료 전이면 NULL';
COMMENT ON COLUMN tb_order.expected_cook_minutes IS '조리 예상 시간 (분) — 수락할 때 고른 10~60분(10분 단위). 수락 전이면 NULL';
COMMENT ON COLUMN tb_order.test_order_yn IS '테스트 주문 여부 — Y(사장님이 보낸 연습 주문, 결제·환불·매출에서 제외) | N(실제 주문)';
COMMENT ON COLUMN tb_order.order_status IS '주문 상태 — PAYMENT_PENDING(결제 대기) | PAID(결제 완료) | COOKING(수락, 조리 중) | COMPLETED(조리 완료) | FAILED(결제 실패) | CANCELED(취소). Java enum OrderStatus가 단일 출처';
```

## 4. API (모두 `OWNER`, 내 가게 주문만)

| 메서드·경로 | 요청 | 응답 `data` |
| --- | --- | --- |
| `GET /api/owner/orders` | — | `{ newOrders, cookingOrders, doneOrders, defaultCookMinutes, hasAnyOrder }` |
| `GET /api/owner/orders/{orderId}` | — | `OrderDetail` |
| `POST /api/owner/orders/{orderId}/accept` | `{ cookMinutes }` | `OrderDetail` |
| `POST /api/owner/orders/{orderId}/reject` | `{ reasonCode }` | `OrderDetail` |
| `POST /api/owner/orders/{orderId}/complete` | — | `OrderDetail` |
| `POST /api/owner/orders/test` | — | `OrderDetail` |
| `GET /api/owner/orders/stream` | — | `text/event-stream` |

- `OrderSummary` = `{ orderId, orderNo, status, statusLabel, itemSummary, totalAmount, address, requestMemo, paidAt, acceptedAt, finishedAt, expectedCookMinutes }`
- `OrderDetail` = `OrderSummary` + `{ items: [{ menuName, quantity, lineAmount }], menuAmount, deliveryFee, phone, cancelReasonLabel }`. 금액은 서버가 계산한다.
- POST는 모두 `@Idempotent`. `cookMinutes`는 10·20·30·40·50·60만, `reasonCode`는 `CodeService.isActiveCode("REJECT_REASON", …)`로 확인한다.
- 가게가 없으면 목록은 빈 보드, 나머지는 `STORE_NOT_FOUND`.
- 새 오류 코드
    - `ORDER_NOT_FOUND`(404, "주문을 찾을 수 없어요") — 없는 주문과 남의 주문을 구분하지 않는다
    - `ORDER_ALREADY_CHANGED`(409, "이미 처리된 주문이에요") — 허용되지 않는 상태 전이. `GlobalExceptionHandler`에서 `ObjectOptimisticLockingFailureException`도 같은 코드로 바꾼다

## 5. 백엔드 구조 (`com.delivery.order`)

| 파일 | 역할 |
| --- | --- |
| `entity/OrderStatus`, `CanceledBy` | enum + 화면 라벨 |
| `entity/OrderEntity`, `OrderItemEntity` | 상태 전이 `accept(int minutes, OffsetDateTime now)`·`reject(String reasonCode, now)`·`complete(now)`, `@Version` |
| `repository/OrderRepository` | 보드·상세·최근 조리 시간 조회 |
| `service/OrderService(Impl)` | 권한 확인, 전이, 이벤트 발송 |
| `service/impl/OrderNoGenerator` | `yyyyMMdd-영숫자6` (한국 날짜, 헷갈리는 0·O·1·I 제외, `SecureRandom`) |
| `event/OrderEventType`, `OrderEventPublisher`, `OrderEventListener`, `OrderStreamRegistry` | 발송, 수신, 화면 연결 관리 |
| `controller/OrderOwnerApiController`, `vo/*` | API |

상태 전이는 허용 상태가 아니면 예외를 던진다.

```java
/** 주문을 수락하고 조리를 시작한다. PAID에서만 가능하다. */
public void accept(int cookMinutes, OffsetDateTime now) {
    requireStatus(OrderStatus.PAID);
    this.orderStatus = OrderStatus.COOKING;
    this.expectedCookMinutes = cookMinutes;
    this.acceptedAt = now;
}
```

발송은 상태 변경과 같은 트랜잭션에서 한다. 개인정보는 넣지 않는다.

```java
/** 주문 이벤트를 모든 WAS에 알린다. 커밋돼야 전달되고 롤백되면 버려진다. */
@Transactional(propagation = Propagation.MANDATORY)
public void publish(Long storeId, Long orderId, OrderEventType type) {
    jdbcTemplate.query("SELECT pg_notify('order_event', ?)", rs -> { },
            storeId + ":" + orderId + ":" + type.name());
}
```

수신기 `OrderEventListener`(`SmartLifecycle`, 데몬 스레드 1개):

- 커넥션 하나를 잡고 `LISTEN order_event` → `PGConnection.getNotifications(5000)` 반복. 25초마다 연결된 모든 화면에 `: ping`을 보낸다. 모든 WAS가 각자 해야 하는 일이라 ShedLock이 걸리는 `@Scheduled`를 쓰지 않는다.
- DB 연결이 끊기면 열려 있던 화면 연결을 모두 닫고 5초 뒤 다시 붙는다. 화면은 재연결하면서 보드를 다시 조회하므로 그사이 놓친 주문도 보인다.
- 종료할 때 `UNLISTEN *` 후 커넥션을 돌려주고 화면 연결을 닫는다.
- `PGConnection`을 코드에서 쓰므로 `build.gradle`의 `org.postgresql:postgresql`을 `runtimeOnly` → `implementation`으로 바꾼다.

`OrderStreamRegistry`는 `가게 ID → SseEmitter 목록`이다. "서버 메모리에 상태 저장 금지"의 예외로, 연결 자체는 그 WAS에만 있을 수 있다(ADR 0022). 제한 시간은 30분(Access 토큰 수명)으로 두어 정지된 계정의 연결이 계속 남지 않게 한다.

보안·프록시에서 꼭 챙길 것:

- `SecurityConfig`의 `dispatcherTypeMatchers`에 `DispatcherType.ASYNC`를 추가한다. SSE가 끝날 때 요청이 한 번 더 내부 전달되는데, JWT 필터는 그때 돌지 않아 권한 오류 로그가 쌓인다. 처음 요청의 권한 검사는 그대로다.
- 응답 헤더 `Cache-Control: no-cache, no-transform`(Next 개발 서버가 압축하느라 모아 두지 않게), `X-Accel-Buffering: no`(Nginx가 모아 두지 않게).

## 6. 프론트 구조

| 파일 | 역할 |
| --- | --- |
| `types/order.ts`, `lib/api/order.ts` | 타입, API 함수 |
| `hooks/useOrderStream.ts` | SSE 연결. 이벤트·재연결 때 콜백 |
| `hooks/useNow.ts` | 30초마다 현재 시각 갱신 ("4분째", 진행 막대) |
| `hooks/useOrderSound.ts` | 알림음 켜고 끄기(`localStorage`), Web Audio로 짧은 소리. 음원 파일 없음 |
| `components/common/OrderStatusBadge.tsx` | 상태 배지 |
| `app/owner/(main)/_components/` | `OrderBoard`, `NewOrderCard`, `CookingOrderCard`, `DoneOrderRow`, `OrderDetailContent`(패널·모바일 공용), `AcceptDialog`, `RejectDialog`, `OwnerOnboarding` |
| `app/owner/(main)/orders/[orderId]/page.tsx` | 모바일 상세. 768px 이상은 `useDesktopRedirect`로 `/owner?orderId=` |

- **SSE 재연결:** 브라우저 `EventSource`는 응답이 401이면 다시 시도하지 않고 멈춘다. `readyState`가 `CLOSED`면 보드를 `apiFetch`로 다시 조회하고(이때 토큰이 재발급된다) 성공하면 새로 연결한다. 실패하면 5초 뒤 반복한다.
- 수락·거절·완료는 `useAsyncAction`으로 서버 확인 뒤에 바꾼다(옵티미스틱 아님). 409면 토스트를 띄우고 보드를 다시 조회한다.
- 이미 화면에 있던 주문 ID를 기억해 **새로 들어온 카드만** 240ms로 내려오고 소리가 난다. 처음 불러올 때는 소리도 움직임도 없다. `prefers-reduced-motion`이면 움직임을 끈다.
- 3분을 넘긴 신규 주문은 주황 테두리와 "N분째 기다리고 있어요" 띠.
- 대화상자는 공용 `Dialog`·`Chip`·`Button size="medium"`, 거절 사유는 `useCodes("REJECT_REASON")`.

## 7. 테스트

- **단위:** 전이 허용 3개, 막아야 하는 전이 전부(예: 조리 중 거절, 완료 뒤 수락), 연락처·주소 가리기, 주문 번호 형식
- **통합:** 수락→완료, 거절, 남의 주문 404, 손님·운영자 403, 조리 시간 15·0·70 거부, 없는 거절 사유 거부, 어제 완료 주문 제외, 끝난 주문 주소 가림, 테스트 주문(메뉴 없음 400), 같은 멱등 키 2회 → 1건
- **동시성:** 같은 주문에 수락과 거절을 동시에 → 하나만 성공, 다른 하나는 409
- **SSE:** 커밋하면 이벤트가 오고 롤백하면 오지 않는다, 다른 가게의 이벤트는 오지 않는다
- **수동:** 시안 대조(390·1024·1280), 테스트 주문이 다른 탭에 바로 뜨는지, 백엔드를 껐다 켠 뒤 복구되는지, 개발 서버(3000)를 거쳐도 알림이 밀리지 않는지

## 8. 작업 순서 (브랜치 `feat/owner-orders`)

| Task | 담당 | 내용 | 끝났다는 기준 |
| --- | --- | --- | --- |
| 1 | Opus | §2 시안 → 사용자 승인, ADR 0023 | 승인 |
| 2 | Sonnet | V10, Entity, 조회·수락·거절·완료·테스트 주문 API + 테스트 | `./gradlew build integrationTest` 통과 |
| 3 | Sonnet | SSE(§5 발송·수신·연결 관리·보안) + 테스트 | 위와 같음 |
| 4 | Sonnet | 프론트 보드·대화상자·상세·첫 사용 안내·알림 | `npm run lint && npm run build` 통과 |
| 5 | Opus | 리뷰, 시안 대조, 실제 확인, 문서(`docs/api/order.md`, `schema.md`, `screens.md`, 기획서 §6), PR | 확인 결과를 PR에 기록 |

## 9. 이번에 하지 않는 것

환불·조리 중 취소(결제 연동 때), 손님용 구독 API(손님 화면 때), 자동 거절, 주문 검색·지난 날짜 조회, 매출 통계.
