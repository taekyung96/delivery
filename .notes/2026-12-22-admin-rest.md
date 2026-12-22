# 운영자 로그인 이력 · 가게 조회 · 주문 조회 + 사장님 지난 주문 — 구현 지시서

사용자가 2026-12-22에 시안대로 구현을 승인했다. 상위 계획: `2026-12-22-admin-phase2.md`(2~4단계).
시안: `.playwright-mcp/mock-rest/*.html` (고치지 않는다. 검색창 안내 문구처럼 글자로 안 보이는 값도 HTML에서 읽는다).

## 공통

- 순서: V14 → ① 로그인 이력 → ② 주문 조회(운영자) → ③ 가게 조회 → ④ 지난 주문(사장님). 단계마다 백엔드 → 화면 → 해당 테스트.
- 모두 **조회 전용**이다. 상태를 바꾸는 버튼·API를 만들지 않는다.
- 목록은 기존 방식 그대로: MyBatis `<select>`, 한 페이지 20건(page 0부터), 필터 건수를 함께 응답. 본보기는 `UserServiceImpl.listOwners`, `MailAdminServiceImpl.listHistories`, 화면은 `OwnersPage`·`HistoriesPage`.
- 필터 건수는 검색어·기간은 적용하고 상태 필터는 적용하지 않는다.
- 새 화면은 `useLoad`, `FilterChips`, `Pagination`, `SearchField`, `ListSkeleton`, `Badge`, `OrderStatusBadge`, `tableClass`, `PageHeader`, `PageBody`를 쓴다. 비슷한 것을 새로 만들지 않는다.
- 768px 이상은 표, 미만은 카드. 1024px에서 표가 넘치면 덜 중요한 열을 1280px 미만에서 숨긴다.
- 날짜는 항상 연도까지(`2026-12-22 14:00`). 모바일 주문 시안과 주문 상세의 `16:48:10`은 이 규칙보다 먼저 그린 것이라 연도까지 보이게 바꾼다. 로그인 이력만 초까지(`formatDateTime.ts`에 함수 추가).
- 필터·검색·페이지는 주소(`?status=&q=&days=&page=`)에 넣지 않고 기존 목록처럼 화면 상태로 둔다. 예외는 아래 ③의 "전체 보기" 링크.
- 다른 도메인의 Repository·Mapper를 직접 부르지 않는다. 목록 SQL에서 이름을 보여 주려고 다른 표를 JOIN하는 것은 기존 `UserAdminMapper`처럼 허용한다.

### 기간 (두 번째 사용처이므로 공용으로)

- 백엔드: 기간 검사·시작 시각 계산을 `global/util/PeriodUtils` 한 곳에 둔다. `days`가 없으면 전체 기간(null), 허용값은 1·7·30·90, 그 밖은 `INVALID_INPUT`.
  시작 시각은 **한국 달력 기준**: N일이면 (오늘 − (N−1))일의 0시(`ClockConfig.SERVICE_ZONE`). `days=1`이 "오늘"이다.
  `MailAdminServiceImpl`의 기존 계산을 지우고 이것으로 바꾼다. 자정 경계를 단위 테스트한다.
- 프론트: `HistoriesPage`의 기간 select를 `components/common/PeriodSelect`로 옮기고 기존 사용처도 바꾼다.
- 화면별 선택지·기본값: 로그인 이력 7/30/90/전체, 기본 7. 운영자 주문 오늘/7/30/90/전체, 기본 오늘. 지난 주문 오늘/7/30/90/전체, 기본 7.

### DB — V14 (파일 하나)

- `tb_user_login_history (created_at)` — 전체 기간순 조회
- `tb_order (created_at)` — 운영자 주문 기간 조회
- `tb_order (store_id, paid_at)` — 지난 주문 기간 조회
- 인덱스 이름은 `db.md` 규칙. V1~V13은 고치지 않는다. 처음 적용하기 전에 내용을 확정한다(적용 뒤 고치면 체크섬 오류). `SchemaMigrationTest`를 맞춘다.

## ① 로그인 이력 — `/admin/logins` (시안 A7, A7-M)

- `GET /api/admin/logins?result=SUCCESS|FAIL&q=&days=&page=` → `auth` 도메인: `LoginHistoryAdminApiController`, 조회는 `LoginHistoryService`에 메서드 추가, `auth/mapper/LoginHistoryMapper`.
- 항목: 일시, 이름, 가린 이메일, 역할(ENUM), 로그인 방식, 성공 여부, 실패 사유, 가린 IP. **가리는 일은 서버가 한다**(`MaskingUtils.maskEmail`, `maskIp`). 원문 IP·이메일·이메일 해시·User-Agent는 응답에 넣지 않는다.
- `user_id`가 없으면(가입하지 않은 이메일) 이름 "—", 이메일 칸 "가입하지 않은 이메일", 역할 "—". 회원과 LEFT JOIN한다.
- 간편 로그인 손님은 이메일이 없다. 이메일 칸에 "카카오 로그인"처럼 방식을 보여 준다.
- 검색: `@`가 있으면 이메일 해시가 정확히 같은 것(이력의 해시 또는 회원의 해시), 아니면 이름 부분 검색.
- 실패 문구는 `loginFailureLabel`에만 둔다. `SOCIAL_ERROR`("간편 로그인 오류")가 빠져 있으니 추가한다.
- 정렬: `created_at DESC, login_history_id DESC`.
- 운영자가 이력 화면을 보는 것 자체는 기록하지 않는다.

## ② 주문 조회 — `/admin/orders`, `/admin/orders/{orderId}` (시안 A4, A4-M, A4-1, A4-1-M)

- `OrderAdminApiController` + `OrderAdminService`(새 인터페이스) + `order/mapper/OrderMapper`. 사장님용 `OrderService`와 섞지 않는다.
- `GET /api/admin/orders?status=&q=&days=&page=`
    - `status`: `PAID` / `COOKING` / `COMPLETED` / `CLOSED`(취소·실패 = `CANCELED`+`FAILED`). 없으면 전체이고 `PAYMENT_PENDING`도 들어간다.
    - 기간·정렬은 `created_at DESC, order_id DESC`. "접수" 칸은 `paid_at`, 없으면 `created_at`.
    - 검색: 주문번호 또는 가게 이름 부분 검색.
- 메뉴 요약은 여러 목록이 같은 규칙을 쓴다. 한 줄이면 `양념치킨`, 수량이 2 이상이면 `양념치킨 2개`, 여러 줄이면 `후라이드치킨 외 1개`(나머지 **줄 수**). Java 한 곳에서 만들고 단위 테스트한다. 목록 한 번에 주문마다 추가 쿼리가 나가지 않게 한다.
- 상태 문구는 기존 `OrderEntity.getStatusLabel` 규칙을 재사용한다(가게 거절은 "거절됨"). 같은 분기를 SQL이나 프론트에 다시 쓰지 않는다. 시안의 "취소됨"과 달라지는 것은 괜찮다.
- 테스트 주문은 "테스트" 배지.
- 상세 `GET /api/admin/orders/{orderId}`: 주문 내용, 결제, 진행 기록, 주문 정보.
    - **개인정보 주의:** 기존 `OrderSummaryResponseVo.from`은 진행 중인 주문이면 주소 전체를 담는다. 운영자 응답은 **상태와 상관없이 항상** 연락처·주소(상세 주소 포함)를 가려야 하므로 이 Vo를 그대로 쓰지 않는다. PAID 주문으로 가려지는지 테스트한다.
    - 진행 기록: 접수 → 수락(조리 N분) → 조리 완료, 또는 취소(누가·사유). 값이 있는 것만 시간순으로. 취소 사유 문구는 `OrderServiceImpl.findCancelReasonLabel`을 함께 쓰도록 옮긴다(복사 금지).
    - 결제 칸: 결제 금액과 "아직 결제를 연결하지 않았어요". 테스트 주문이면 "테스트 주문이라 결제가 없어요". `tb_payment`는 읽지 않는다.
    - 없는 주문은 `ORDER_NOT_FOUND`.
    - 가게 이름은 가게 상세로, 목록 행은 주문 상세로 링크한다.

## ③ 가게 조회 — `/admin/stores`, `/admin/stores/{storeId}` (시안 A3, A3-M, A3-1)

- `StoreAdminApiController` + `StoreAdminService` + `store/mapper/StoreMapper`. `use_yn = 'Y'`인 가게만.
- `GET /api/admin/stores?status=OPEN|CLOSED&q=&page=`: 가게 이름, 분류 코드들, 사장님(ID·이름), 영업 여부, 메뉴 수(삭제 제외), 등록일. 검색은 가게 이름 또는 사장님 이름. 분류 JOIN과 메뉴 수 JOIN을 한꺼번에 걸면 건수가 곱해진다 — 하위 쿼리로 센다. 분류가 2개 이상인 가게로 테스트한다.
- 분류 이름은 사장님 상세처럼 프론트가 코드 API로 바꾼다.
- 상세 `GET /api/admin/stores/{storeId}`: 가게 정보(사진·분류·사장님·주문 조건·등록일·영업 상태) + 메뉴(이름·가격·품절) + 최근 주문 5건. 세 도메인을 엮는 일은 `UserAdminApiController`처럼 컨트롤러가 각 Service를 불러 합친다(Service끼리 순환 참조가 생기지 않게). 없는 가게는 `STORE_NOT_FOUND`.
- 최근 주문의 "전체 보기" → `/admin/orders?q={가게 이름}`. 주문 조회 화면은 `q`가 주소에 있으면 검색창에 채우고 기간을 전체로 시작한다. `SearchField`에 초깃값이 없으면 추가한다. `useSearchParams`에는 `Suspense` 경계가 필요하다.
- 사장님 이름은 `/admin/owners/{userId}`로 링크한다. 상세의 모바일·태블릿 시안은 없다: 모바일은 시안 A4-1-M과 같은 순서로 카드를 한 줄로 쌓는다.

## ④ 지난 주문(사장님) — `/owner/orders` (시안 O9, O9-M)

- `GET /api/owner/orders/history?status=COMPLETED|CLOSED&days=&page=` → 기존 `OrderOwnerApiController`·`OrderService`에 추가, SQL은 `OrderMapper`. **로그인한 사장님 가게의 주문만**(기존 `requireStore`). 가게가 없으면 빈 목록. 남의 가게 주문이 섞이지 않는지 테스트한다.
- 끝난 주문만: `COMPLETED`, 그리고 시스템 취소가 아닌 `CANCELED`. 오늘 끝난 주문도 포함한다. 기간·정렬은 접수 시각(`paid_at DESC, order_id DESC`).
- 필터 칩: 전체 / 조리 완료 / 거절·취소. 시안의 "거절"은 나중에 손님 취소가 생기면 전체 건수와 맞지 않아 "거절·취소"로 바꾼다.
- 합계: 고른 기간의 `COMPLETED`이면서 **테스트가 아닌** 주문의 건수와 금액. 서버가 SQL로 계산한다. 상태 필터를 바꿔도 합계는 그대로다. 테스트 주문·거절 제외를 테스트한다.
- 행을 누르면 768px 이상은 오른쪽 상세 패널(`/owner/orders?orderId=`), 모바일은 기존 `/owner/orders/{id}`. 접수 보드의 `OrderDetailPanel`·`OrderDetailContent`·`useOrderDetail`을 재사용한다. 두 화면이 함께 쓰는 컴포넌트는 규칙에 맞는 공용 위치로 옮긴다.
- 모바일 상세의 뒤로 가기는 온 곳으로 돌아가야 한다(보드에서 왔으면 보드, 지난 주문에서 왔으면 지난 주문). 접수 보드의 기존 동작을 깨지 않는다.

## 메뉴

- `ADMIN_MENU`: 사장님 관리 → 가게 조회 → 주문 조회 → 메일 관리 → 로그인 이력. 파일 위 주석의 "아직 화면이 없어" 문구를 고친다.
- `OWNER_MENU`: 주문 접수 → 지난 주문 → 가게 관리 → 메뉴 관리. `/owner`는 `exact`라 겹치지 않는다. 아이콘은 시안을 따른다.
- 새 `page.tsx`마다 `export const instant = false`.

## 테스트

- 단위: `PeriodUtils`, 메뉴 요약, 진행 기록.
- 통합(`@Tag(INTEGRATION)`): 도메인마다 한 클래스. 목록 필터·검색·건수, 위에 굵게 적은 개인정보·권한·합계 규칙, 운영자 API를 사장님이 부르면 403.
  로컬 DB에 이미 데이터가 있으므로 전체 건수를 고정값으로 비교하지 않는다. 만든 데이터는 롤백한다.
- 실행: `./gradlew build`와 `./gradlew integrationTest`를 차례로(PC 메모리가 적어 프론트 빌드와 동시에 돌리지 않는다). `./gradlew clean`은 쓰지 않는다.
- 프론트: `npx tsc --noEmit`, `npm run lint`, `npm run build`.
- 브라우저: `.playwright-mcp/verify12.js` 방식으로 `**/api/**`를 가짜 응답으로 바꾼 `.playwright-mcp/verify-rest.js`를 만든다. `node node_modules/next/dist/bin/next start -p 3100`을 1280·1024·390에서 확인한다. 가로 넘침, 필터·기간·검색·페이지 이동, 상세 이동과 뒤로 가기, 빈 목록, 오류, 지난 주문 패널 열기·Esc 닫기, **접수 보드에서 상세 열기(기존 기능)**까지 눌러 본다. 1분 안팎에 끝나게 나눈다. 캡처는 `.playwright-mcp/shots-rest/`.
- 끝나면 3100번이 꺼졌는지 확인한다. 8080·3000은 띄우지 않는다.

## 문서

`docs/api/admin.md`, 주문 API 문서, `docs/design/screens.md`(경로 ↔ 시안), `docs/db/schema.md`(V14). 새 설계 결정은 없으므로 ADR은 쓰지 않는다. 필요해 보이면 이유를 보고한다.

## 하지 않는 것

주문 강제 취소·환불, 엑셀 내려받기, 가게 정보 수정, 통계 그래프, 손님 목록, 실시간 갱신.

## 지킬 것

- `.env*` 파일은 읽지도 고치지도 않는다. DB를 지우거나 직접 고치지 않는다.
- 커밋·push·PR을 하지 않는다. `.mcp.json`은 건드리지 않는다.
- 주석은 역할만 짧게. 들여쓰기 4칸. 화면 문구는 "~해요" 말투.
- 지시서와 다르게 한 것, 시안 없이 만든 것, 확인하지 못한 것을 한국어로 보고한다. 테스트가 실패하면 숨기지 말고 그대로 적는다.
