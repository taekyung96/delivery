# 주문 API (사장님)

모두 `OWNER` 권한이 필요하고, 로그인한 사장님 가게의 주문만 다룬다. 결정 배경은 [ADR 0022](../adr/0022-realtime-sse.md)·[ADR 0023](../adr/0023-order-accept-flow.md)에 있다.

| 메서드·경로 | 요청 | 응답 `data` |
| --- | --- | --- |
| `GET /api/owner/orders` | — | `{ newOrders, cookingOrders, doneOrders, defaultCookMinutes, hasAnyOrder }` |
| `GET /api/owner/orders/{orderId}` | — | `OrderDetail` |
| `POST /api/owner/orders/{orderId}/accept` | `{ cookMinutes }` — 10·20·30·40·50·60 | `OrderDetail` |
| `POST /api/owner/orders/{orderId}/reject` | `{ reasonCode }` — 코드 그룹 `REJECT_REASON` | `OrderDetail` |
| `POST /api/owner/orders/{orderId}/complete` | — | `OrderDetail` |
| `POST /api/owner/orders/test` | — | `OrderDetail` |
| `GET /api/owner/orders/stream` | — | `text/event-stream` |

- `OrderSummary`: `orderId, orderNo, status, statusLabel, itemSummary, totalAmount, address, requestMemo, paidAt, acceptedAt, finishedAt, expectedCookMinutes`
- `OrderDetail`: `OrderSummary` + `items[{ menuName, quantity, lineAmount, options: [{ optionGroupName, optionName, extraAmount }] }], menuAmount, deliveryFee, phone, cancelReasonLabel, canceledBy`
- `doneOrders`는 오늘(한국 시간) 끝난 주문 최근 50건이다. 결제 전·결제 실패·시스템 취소 주문은 목록과 상세에 나오지 않는다.
- 연락처는 항상 가린다. 주소는 신규·조리 중만 전체이고 끝난 주문은 가린다.
- `POST`는 모두 `Idempotency-Key` 헤더가 필요하다(ADR 0021).
- 테스트 주문은 판매 중인 첫 메뉴 1개로 만들며 `test_order_yn = 'Y'`로 구분한다. 필수 옵션 그룹마다 품절이 아닌 첫 선택지 1개를 담고 추가 금액을 더한다(모두 품절인 그룹은 건너뛴다).
- `options`는 주문 시점의 복사본이다(ADR 0030). `extraAmount`는 메뉴 1개 기준이고 `lineAmount`에 포함돼 있다. 운영자 주문 상세의 `items`도 같은 모양이다.

## 실시간 알림 (`/stream`)

- 이벤트 이름: `ORDER_PAID`, `ORDER_ACCEPTED`, `ORDER_COMPLETED`, `ORDER_CANCELED`. 본문은 `{ "orderId": 1 }`뿐이다. 화면은 이벤트를 받거나 다시 연결되면 목록을 다시 조회한다.
- 25초마다 `: ping`을 보내고, 30분이 지나면 서버가 연결을 끝낸다(브라우저가 다시 연결한다).
- 서버 한 대가 `LISTEN`용 DB 커넥션 1개를 계속 쓴다.

## 오류

| 코드 | HTTP | 상황 |
| --- | --- | --- |
| `STORE_NOT_FOUND` | 404 | 가게가 없다. 목록 조회만 빈 보드를 돌려준다 |
| `ORDER_NOT_FOUND` | 404 | 없는 주문이거나 다른 가게의 주문 |
| `ORDER_ALREADY_CHANGED` | 409 | 이미 처리된 주문이거나 허용되지 않는 상태 변경 |
| `INVALID_INPUT` | 400 | 조리 시간·거절 사유가 목록에 없거나, 테스트 주문을 만들 판매 중 메뉴가 없다 |

## 사장님 지난 주문

`GET /api/owner/orders/history?status=COMPLETED|CLOSED&q=&from=&to=&page=` (`OWNER`)

- 대상: 결제 시각이 있는 주문 중 조리 완료 또는 거절·취소. 자동 취소(`canceled_by=SYSTEM`)는 뺀다. 본인 가게 주문만 나온다.
- `q`는 주문번호 일부, `from`·`to`는 `YYYY-MM-DD`(한국 날짜, 양 끝 포함, 둘 다 없으면 전체, 최대 366일), 한 쪽 20건.
- 응답: `{ items, page, totalPages, totalCount, counts: { all, completed, closed }, sales: { count, amount } }`
- `sales`는 조리 완료 건수·합계다. **테스트 주문과 거절·취소는 뺀다.** 기간만 적용하고 상태 필터·검색어는 적용하지 않는다.
- 상세는 기존 `GET /api/owner/orders/{orderId}`를 쓴다.
- `GET /api/owner/orders/history/file?status=&q=&from=&to=` — 같은 조건의 모든 주문 xlsx. 열: 접수·주문번호·메뉴·금액·상태·구분. 받을 때마다 `tb_owner_download_log`에 남긴다(ADR 0048). 10,000건을 넘으면 400, 가게가 없으면 `STORE_NOT_FOUND`.

## 손님 취소·환불 (`CUSTOMER`, ADR 0040)

- `POST /api/orders/{orderNo}/cancel` — `{ reasonCode, memo }`. 코드 그룹 `CANCEL_REASON`, `memo`는 100자 이하이며 `ETC`일 때만 저장한다. `Idempotency-Key` 필요. 응답 `data`는 없다.
- 결제 완료(`PAID`)인 내 주문만 취소한다. 남의 주문은 `ORDER_NOT_FOUND`, 수락·거절된 주문은 `ORDER_ALREADY_CHANGED`.
- `GET /api/orders/{orderNo}`에 `refundStatus`(`PENDING`·`DONE`·null), `refundedAt`, `paymentMethod`를 담는다. 결제가 없는 주문은 모두 null.
- `GET /api/orders`의 항목에 `refundStatus`, `storeImageUrl`을 담는다.
- `GET /api/orders?unfinished=true`는 탈퇴를 막는 주문만 준다: 결제 완료·조리 중이거나 결제 승인·취소가 끝나지 않은 주문.
- 손님이 탈퇴한 주문은 사장님·운영자 응답의 `address`·`phone`·`requestMemo`가 null이다(ADR 0047).
