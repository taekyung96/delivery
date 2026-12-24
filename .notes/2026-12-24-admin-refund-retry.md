# 운영자 환불 실패 목록과 재시도

시안: `AdminOrdersRefundFailed`·`AdminOrderRefundFailed`와 모바일 2개. 결정은 ADR 0041.

## 할 일

- [x] V28: `tb_payment`에 `cancel_failure_code`·`cancel_attempted_at`·`cancel_failure_count`
- [x] 토스 취소 실패 코드를 결과로 돌려주고 결제에 저장
- [x] 재시도 간격: 1~3번 실패 1분, 4~6번 10분, 7번부터 1시간. 시도할 때가 된 것부터 처리
- [x] 승인 확인과 환불 재시도를 따로 조회해 한쪽이 밀려도 다른 쪽이 막히지 않게 함
- [x] `POST /api/admin/orders/{orderId}/refund/retry` — 주문 조회 권한, 작업 기록 "환불 다시 시도"
- [x] 주문 목록 "환불 실패" 필터·건수·배지, 주문 상세 결제 칸
- [x] 작업 기록에 "주문" 종류 추가

## 하지 않은 것

- 부분 환불, 운영자 알림(메일 등), 여러 건 한꺼번에 재시도
