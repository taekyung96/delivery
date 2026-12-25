# 매출·정산 API (사장님)

모두 `OWNER` 권한이 필요하고 로그인한 사장님 가게만 조회한다. 엑셀을 받으면 받은 기록이 남고, 나머지는 조회 전용이다. 결정 배경은 [ADR 0029](../adr/0029-owner-sales-settlement.md).

| 메서드·경로 | 요청 | 응답 `data` |
| --- | --- | --- |
| `GET /api/owner/sales/home` | — | `{ today, todaySales{ amount, count, average, changeRate }, month{ amount, changeRate }, nextSettlement{ amount, payDate } }` |
| `GET /api/owner/sales` | `from`, `to` (`YYYY-MM-DD`). 둘 다 없으면 최근 7일 | `{ today, from, to, summary, previous, change, days, hours, menus }` |
| `GET /api/owner/settlements` | — | `{ next, rules{ brokerageFeePercent, paymentFeePercent }, settlements }` |
| `GET /api/owner/sales/file` | `/api/owner/sales`와 같음 | xlsx. 날짜별(날짜·주문·매출·주문당 평균·거절), 하루면 시간대별(시간·주문·매출) |
| `GET /api/owner/settlements/file` | — | xlsx. 화면에 보이는 최근 12주 정산 내역 |

- 엑셀은 받을 때마다 `tb_owner_download_log`에 남긴다. 기록하지 못하면 파일도 주지 않는다([ADR 0048](../adr/0048-excel-download-log.md)).
- `summary`·`previous`·`change`: `amount, count, average, rejectedCount`. `change`는 증감 %(정수)이며 앞 기간이 0이면 `null`.
- `days`: from~to 모든 날짜. `date, amount, count, average, rejectedCount, settlementDay, level`(기간 최고 매출 대비 색 단계 0~3).
- `hours`: `from = to`일 때만 0~23시 `{ hour, amount, count }`, 아니면 빈 배열.
- `menus`: 상위 5개 `{ menuId, menuName, quantity, amount, ratio }` (`ratio`는 1위 대비 %, 배달팁 제외).
- 정산 주 (`next`, `settlements[]`): `from, to, orderCount, salesAmount, brokerageFee, paymentFee, feeAmount, settlementAmount, payDate, status, statusLabel`. 상태는 `CALCULATING`·`SCHEDULED`·`SETTLED`.
- 가게가 없는 사장님은 0으로 채운 응답을 받는다.

## 집계 기준

- 매출은 `COMPLETED` 주문의 `total_amount`, 날짜는 `completed_at`의 서울 날짜. 테스트 주문은 뺀다.
- 거절은 `canceled_by = 'OWNER'`인 취소 주문, 날짜는 `canceled_at`.
- 비교는 같은 길이의 바로 앞 기간. 기간에 오늘이 있으면 앞 기간도 같은 시각까지만 센다.
- 정산은 월~일 매출을 다음 주 수요일 기준으로 계산한다. 실제 지급은 없다.

## 오류

| HTTP | 상황 |
| --- | --- |
| 400 | 날짜 형식 오류, `from`·`to` 중 하나만 있음, `from > to`, 31일 초과 |
| 403 | 사장님이 아님 |
