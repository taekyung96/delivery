# 손님 주문 → 토스 결제 승인 계획

- 날짜: 2026-12-23
- 브랜치: `feat/customer-order-payment` (운영자·사장님 작업 `feat/menu-option-admin-tools` 위에서 시작)
- 시안(승인): `StoreList`·`StoreListEmpty`·`StoreListWeb`·`StoreDetail`·`StoreDetailSticky`·`StoreDetailWeb`·`MenuAddSheet`·`CustomerMenuOptionSelect`·`Cart`·`CartMinimum`·`CartOtherStore`·`LoginSheet`·`Checkout`·`CheckoutWeb`·`Main`·`PayResultSuccess`·`PayResultFail`·`PayResultPending`·`OrderStatus`·`OrderHistory`

## 용어

| 용어        | 한 줄 뜻                                                                | 여기서 쓰는 곳                          |
| ----------- | ----------------------------------------------------------------------- | --------------------------------------- |
| 결제 승인   | 손님이 카드 인증을 마친 뒤 서버가 토스에 "이 금액을 결제해라" 하는 요청 | `POST /api/payments/confirm`            |
| paymentKey  | 토스가 결제 1건마다 주는 고유 값                                        | 승인·조회·취소. 로그에 남기지 않는다    |
| 멱등 키     | 같은 요청을 여러 번 보내도 한 번만 처리되게 하는 값                     | 주문 만들기, 토스 승인·취소             |
| 본문 해시   | 요청 내용을 고정 길이 값으로 바꾼 것. 내용이 같은지 비교할 때 쓴다      | 같은 멱등 키를 다른 주문에 쓰는 일 차단 |
| 결제 재확인 | 승인 결과를 모를 때 토스에 다시 물어보는 일                             | 1분마다 도는 예약 작업, "다시 확인하기" |

## 결정

| #   | 결정                                                                                                                                   |
| --- | -------------------------------------------------------------------------------------------------------------------------------------- |
| D1  | 장바구니는 브라우저(localStorage)에 가게·메뉴·옵션 ID와 수량만 둔다. 이름·금액은 두지 않는다                                           |
| D2  | 화면은 금액을 계산하지 않는다. 담기 버튼·장바구니 금액은 `POST /api/orders/quote`(금액 미리보기, 저장 없음) 응답만 보여 준다           |
| D3  | "결제하기"를 누르면 주문을 `PAYMENT_PENDING`으로 만들고 토스 창을 연다. 다시 누르면 새 주문을 만든다. 30분 지난 결제 대기는 `FAILED`   |
| D4  | 토스 `orderId`는 우리 주문번호(`order_no`)다                                                                                           |
| D5  | 승인 API는 `tb_payment`의 주문당 1건 고유 제약으로 중복을 막는다. 같은 요청이 또 오면 저장된 결과를 주거나 토스에 조회한다             |
| D6  | 주문 만들기는 `@Idempotent` + 본문 해시로 막는다 (ADR 0021 남은 일)                                                                    |
| D7  | 승인 결과를 모르면 `CONFIRMING`으로 남기고 재확인한다. 승인됐는데 요청한 지 10분이 지났거나 주문을 결제 완료로 바꿀 수 없으면 취소한다 |
| D8  | 처음에는 주소를 직접 입력한다. 우편번호 검색과 지난 주문 주소는 다음 작업                                                              |

## 상태

```
주문  PAYMENT_PENDING ─승인→ PAID        ─실패·만료→ FAILED
결제  CONFIRMING ─승인→ DONE             ─거절→ FAILED
      CONFIRMING·DONE ─자동 취소 필요→ CANCEL_PENDING ─→ CANCELED
```

## 승인 흐름

1. 트랜잭션 ①: 주문 행을 잠그고 내 주문·결제 대기·금액 일치를 확인한다. 결제 행을 `CONFIRMING`으로 넣는다.
2. 트랜잭션 밖: 토스 승인 요청. 금액은 저장된 주문 금액을 쓴다.
3. 트랜잭션 ②: 승인이면 결제 `DONE` + 주문 `PAID` + 사장님 알림. 확실한 거절이면 둘 다 `FAILED`. 시간 초과·5xx·저장 실패면 `CONFIRMING` 그대로 두고 화면에 `CONFIRMING`을 준다.

## API

| 메서드·경로                       | 권한     | 하는 일                                                                                            |
| --------------------------------- | -------- | -------------------------------------------------------------------------------------------------- |
| `GET /api/stores`                 | 비로그인 | 가게 전체. 영업 중 먼저. 분류는 화면에서 거른다                                                    |
| `GET /api/stores/{storeId}`       | 비로그인 | 가게 1곳                                                                                           |
| `GET /api/stores/{storeId}/menus` | 비로그인 | 카테고리 + 메뉴 + 옵션                                                                             |
| `POST /api/orders/quote`          | 비로그인 | 줄마다 이름·옵션·금액·담을 수 없는 이유, 합계, 최소 주문까지 남은 금액                             |
| `POST /api/orders`                | CUSTOMER | 주문 만들기. 화면이 본 총액과 다르면 `ORDER_AMOUNT_CHANGED`                                        |
| `GET /api/orders`                 | CUSTOMER | 내 주문 목록. 결제 대기·실패는 뺀다(재확인 중인 것은 보인다)                                       |
| `GET /api/orders/{orderNo}`       | CUSTOMER | 내 주문 상세. 주소·연락처는 가려서 준다                                                            |
| `POST /api/payments/confirm`      | CUSTOMER | 승인. 결과는 `DONE`·`FAILED`·`CONFIRMING`·`CANCEL_PENDING`·`CANCELED`. 다시 부르면 상태만 확인한다 |

## 작업 순서

- [x] 1. V25 + 본문 해시 비교 + 테스트
- [x] 2. 손님 가게·메뉴 조회 API
- [x] 3. 금액 미리보기·주문 만들기·내 주문 조회 + 테스트
- [x] 4. 토스 호출 코드·승인·재확인·만료·자동 취소 + 동시 요청 테스트 + ADR 0039
- [x] 5. 화면: 가게 목록·상세·메뉴 담기·장바구니
- [x] 6. 화면: 주문서(토스 영역)·결제 결과·주문 상태·주문 내역
- [x] 7. 시안 대조(390·768·1280) + 실제 테스트 키로 결제 (2026-12-24 퀵계좌이체 테스트 결제 승인 확인, 카드·간편결제 승인은 미확인)

## 이번에 하지 않는 것

가게 거절 환불, 손님 취소, 웹훅(토스가 결제 상태를 알려 주는 요청), 운영자 환불 재시도, 우편번호 검색. 가게가 거절해도 아직 환불되지 않으므로 **환불은 바로 다음 작업**이다.

## 화면 구현 지침 (5~7단계)

시안 원본은 `.playwright-mcp/mock-customer/html/*.dc.html`, 캡처는 `.playwright-mcp/mock-customer/*.png`. 시안의 여백·글자 크기·색을 그대로 따르고, 코드에는 디자인 토큰만 쓴다. 시작 전에 `CLAUDE.md`, `.claude/rules/frontend.md`, `frontend/node_modules/next/dist/docs/`의 해당 문서를 읽는다.

### 경로

| 경로                | 화면                                              | 로그인    |
| ------------------- | ------------------------------------------------- | --------- |
| `/`                 | 가게 목록                                         | 필요 없음 |
| `/stores/[storeId]` | 가게 상세 + 메뉴 담기 (PC는 오른쪽 장바구니 패널) | 필요 없음 |
| `/cart`             | 장바구니                                          | 필요 없음 |
| `/checkout`         | 주문서 + 토스 결제 수단·약관                      | 필요      |
| `/payments/success` | 승인 중 → 성공·실패·확인 지연                     | 필요      |
| `/payments/fail`    | 결제창에서 실패·취소하고 돌아온 화면              | 필요      |
| `/orders`           | 주문 내역                                         | 필요      |
| `/orders/[orderNo]` | 주문 상태                                         | 필요      |

### 파일

| 파일                                                             | 역할                                                                    |
| ---------------------------------------------------------------- | ----------------------------------------------------------------------- |
| `types/store.ts`·`menu.ts`·`order.ts`에 추가, `types/payment.ts` | 서버 응답 타입. 금액 미리보기, 주문 만들기, 손님 주문 상세, 결제 결과   |
| `lib/api/customerStore.ts`·`customerOrder.ts`·`payment.ts`       | 손님 API 호출. 모두 `apiFetch`를 거친다                                 |
| `lib/utils/cart.ts`, `hooks/useCart.ts`                          | 장바구니 저장·읽기. `useSyncExternalStore`로 다른 탭과 맞춘다           |
| `hooks/useCartQuote.ts`                                          | 장바구니가 바뀌면 `POST /api/orders/quote`. 늦게 온 이전 응답은 버린다  |
| `components/layout/CustomerLayout.tsx`                           | PC 위쪽 메뉴, 모바일 아래 탭                                            |
| `lib/utils/loginReturn.ts`                                       | 로그인 뒤 돌아갈 경로를 `sessionStorage`에 두고 `/`에서 이어서 이동한다 |

### 규칙

- 장바구니에는 `{ storeId, items: [{ menuId, menuOptionIds, quantity }] }`만 둔다. 읽을 때 모양을 검사하고 깨졌으면 비운다. 같은 메뉴 + 같은 옵션을 다시 담으면 수량을 더한다(최대 99).
- 담기 버튼의 금액도 직접 계산하지 않는다. 고른 옵션·수량으로 quote를 불러 보여 준다. 응답을 기다리는 동안 금액 자리만 비우고 버튼은 잠근다.
- `unavailableReason`이 있는 줄은 이유를 보여 주고 삭제할 수 있게 한다. `orderable`이 false면 주문 버튼을 잠근다. 빈 장바구니에서는 quote를 부르지 않는다.
- 로그인하지 않고 주문하기를 누르면 `LoginSheet`를 연다. 돌아갈 경로는 `/`로 시작하고 `//`·`/\`로 시작하지 않는 것만 허용한다.
- 다른 역할(사장님·운영자)로 로그인했으면 손님 로그인이 필요한 것으로 본다.
- 주문서: 입력값(주소·연락처)은 결제 실패 뒤 다시 쓰도록 `sessionStorage`에 두고 결제가 끝나면 지운다. `localStorage`에는 두지 않는다.
- 토스: npm `@tosspayments/tosspayments-sdk`의 `loadTossPayments(NEXT_PUBLIC_TOSS_CLIENT_KEY)` → `widgets({ customerKey: ANONYMOUS })` → `setAmount`(quote의 총액) → `renderPaymentMethods`·`renderAgreement` → 버튼을 누르면 주문을 만들고 `requestPayment`. 화면이 사라질 때 위젯을 정리하고, 개발 모드의 두 번 실행에서도 한 번만 그린다.
- `requestPayment`가 창 닫기로 끝나면 주문서에 그대로 머문다.
- `/payments/success`: `paymentKey`·`orderId`·`amount`를 그대로 서버에 보낸다. 받은 뒤 주소에서 `paymentKey`를 지운다. 콘솔에 남기지 않는다. 화면 결과는 서버 `status`로만 정한다.

| 서버 `status`                | 화면                                                                                                           |
| ---------------------------- | -------------------------------------------------------------------------------------------------------------- |
| `DONE`                       | `PayResultSuccess`. 장바구니와 주문서 입력값을 지운다                                                          |
| `FAILED`                     | `PayResultFail` + `failureMessage`                                                                             |
| `CONFIRMING`                 | `PayResultPending`. "다시 확인하기"는 같은 승인 API를 다시 부른다                                              |
| `CANCEL_PENDING`·`CANCELED`  | `PayResultFail` 모양, 문구는 "결제를 취소했어요 / 결제된 금액은 돌려드려요". "빠져나가지 않았다"는 쓰지 않는다 |
| 응답을 못 받음(네트워크·5xx) | `PayResultPending`. 실패로 단정하지 않는다                                                                     |

- `/payments/fail`은 승인 전이라 돈이 빠져나가지 않은 것이 확실하다. 주소의 `message`는 누구나 바꿀 수 있어 그대로 보여 주지 않고 `code`로 우리 문구를 고른다.
- 주문 상태 화면은 진행 중일 때만 15초마다 다시 읽고, 화면이 가려져 있으면 쉰다.
- 시안에 있지만 이번에 만들지 않는 것 (뒷받침하는 기능이 없다):

| 시안의 요소                                           | 이번 처리                                                            |
| ----------------------------------------------------- | -------------------------------------------------------------------- |
| "내 정보" 탭·메뉴                                     | 화면 시안이 없다. 탭과 메뉴에서 뺀다. 시안 승인 뒤 넣는다            |
| 주문 내역의 "같은 메뉴 담기"                          | 주문에 옵션 ID가 남지 않아 뺀다                                      |
| 주문 내역의 "환불 처리 중"·"환불 내역 보기"           | 환불 작업 때 넣는다. 취소·거절된 주문은 상태 배지와 "주문 상세"만    |
| `OrderRejected`의 환불 줄·환불 안내 문구              | 환불이 아직 없으므로 쓰지 않는다. 취소됐다는 안내와 사유만 보여 준다 |
| 주문 취소(`CancelSheet`), 주소 "변경", 지난 주문 주소 | 뺀다                                                                 |

- 시안 `OrderHistory`는 날짜에 연도가 없다. 규칙대로 연도까지 보여 준다. 결제 확인 중인 주문도 목록에 나오며 누르면 주문 상태 화면으로 간다.
- 움직임: 모바일 목록→상세 화면 전환, 결제 완료 컨페티 1회(다시 들어오면 없음). `prefers-reduced-motion`이면 모두 끈다. 컨페티는 라이브러리 없이 CSS로 만든다.
- 상태 표시: 첫 로딩은 `PageLoading`, 목록은 스켈레톤, 실패는 `LoadError` 시안, 저장 결과는 `Toast`(모바일은 아래 고정 단추 바로 위).
- PC 장바구니(`/cart`)와 결제 결과·주문 상태·주문 내역은 가운데 한 줄(최대 560px). 태블릿은 모바일 배치를 넓게, 가게 카드 2열.

### 확인

- `npx eslint . --max-warnings 0`, `npm run build`
- 390·768·1280 폭 캡처를 시안과 비교. 키보드만으로 담기 → 주문서까지 이동
- 실제 테스트 키로: 카드 승인, 결제창 닫기, 성공 화면 새로고침, 뒤로 가기, 두 탭 동시 결제
