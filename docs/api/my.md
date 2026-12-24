# 손님 내 정보 API

모두 `CUSTOMER` 권한이 필요하고 로그인한 본인 것만 다룬다. 결정 배경은 [ADR 0042](../adr/0042-customer-address.md), 탈퇴는 [ADR 0047](../adr/0047-customer-withdrawal-and-retention.md)에 있다.

| 메서드·경로 | 요청 | 응답 `data` |
| --- | --- | --- |
| `GET /api/my` | — | `{ userName, provider, addressCount, reviewCount }` — `provider`는 `KAKAO`·`NAVER`·`GOOGLE` |
| `DELETE /api/my` | — | — 탈퇴한다. 개인정보를 지우고 모든 기기에서 로그아웃하며 로그인 쿠키를 지운다 |
| `PUT /api/my/name` | `{ userName }` — 앞뒤 공백을 뗀 2~20자 | — |
| `GET /api/my/addresses` | — | `Address[]` — 기본, 최근 등록 순서. 연락처는 가림 |
| `GET /api/my/addresses/{userAddressId}` | — | `Address` — 연락처 전체 |
| `POST /api/my/addresses` | `AddressInput` | `{ userAddressId }` |
| `PUT /api/my/addresses/{userAddressId}` | `AddressInput` | — |
| `PUT /api/my/addresses/{userAddressId}/default` | — | — |
| `DELETE /api/my/addresses/{userAddressId}` | — | — |

- `Address`: `userAddressId, addressName, address, addressDetail, receiverPhone, defaultAddress`
- `AddressInput`: `addressName`(1~20자), `address`(1~200자), `addressDetail`(100자까지, 없어도 됨), `receiverPhone`, `defaultAddress`
- 기본 배송지를 `defaultAddress: false`로 고쳐도 기본으로 남는다. 다른 배송지를 기본으로 정해야 바뀐다.
- `POST`는 `Idempotency-Key` 헤더가 필요하다(ADR 0021).

## 오류

| 코드 | HTTP | 상황 |
| --- | --- | --- |
| `ADDRESS_NOT_FOUND` | 404 | 없는 배송지이거나 다른 손님의 배송지 |
| `ADDRESS_LIMIT` | 409 | 배송지가 이미 10곳이다 |
| `WITHDRAW_BLOCKED` | 409 | 진행 중인 주문이나 끝나지 않은 승인·환불이 있어 탈퇴할 수 없다. 해당 주문은 `GET /api/orders?unfinished=true` |
| `INVALID_INPUT` | 400 | 입력값이 규칙에 맞지 않는다 |
