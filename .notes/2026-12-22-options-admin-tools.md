# 메뉴 옵션 · 시스템 설정 · 작업 기록 · 공지 · 운영자 2차 인증 — 구현 지시서

사용자가 2026-12-22에 시안과 추천안을 승인하고 개발을 요청했다. 브랜치: `feat/menu-option-admin-tools`.
시안: `.playwright-mcp/mock-opt/`의 `.html`·`.png`(이름은 각 파트에 적음). 고치지 않는다. 숫자·이름은 예시다.

승인된 선택: ① 옵션은 **메뉴마다 따로** 가진다(같은 옵션은 복사). ② '오늘 하루 보지 않기'는 **기기별**로 기억한다.

## 진행 순서

| 파트 | 내용 | 마이그레이션 | ADR |
| ---- | ---- | ------------ | --- |
| 1 | 메뉴 옵션 | V18 | 0030 |
| 2 | 시스템 설정 테이블 + 작업 기록 | V19 | 0031 |
| 3 | 공지·이벤트 | V20 | 0032 |
| 4 | 운영자 2차 인증(처음에는 꺼짐) | V21 | 0033 |

파트마다 백엔드 → 프론트 → 문서 → 검증 순서로 끝낸 뒤 다음으로 간다. 앞 파트의 코드를 뒤 파트가 쓴다.

## 공통 규칙

- `CLAUDE.md`, `.claude/rules/{backend,db,frontend}.md`를 먼저 읽는다. 들여쓰기 4칸, 주석은 역할만 한국어로, 테이블·컬럼마다 `COMMENT ON`.
- `.env*` 파일은 읽지도 고치지도 않는다(`.env.example` 포함). 비밀값·토큰·이메일·IP 원문을 로그·출력·문서에 남기지 않는다.
- V1~V17은 고치지 않는다. 통합 테스트를 돌리면 로컬 DB에 새 마이그레이션이 적용되므로 **SQL을 다 확인한 뒤** 처음 돌린다. 적용된 뒤 고칠 것이 생기면 파일을 고치거나 DB 이력을 손대지 말고 멈추고 보고한다.
- `./gradlew clean`, `rm -rf`, 강제 push 금지. 커밋·push·PR은 하지 않는다(검토 후 메인 세션이 한다).
- 8080·3000 서버와 다른 프로그램을 켜거나 끄지 않는다. 화면 확인용으로 켠 것은 직접 켠 것만 끈다.
- 실제 메일을 보내지 않는다(테스트는 `JavaMailSender` 대역).
- 공용 컴포넌트를 먼저 찾아 쓴다: `Dialog`·`ConfirmDialog`·`Button`·`Switch`·`TextField`·`SelectField`·`AmountField`·`FilterChips`·`ListToolbar`·`ListState`·`ListCard`·`Pagination`·`PeriodSelect`·`SearchField`·`NoticeBox`·`RichTextEditor`·`DragSortList`·`tableClass`, 훅 `useAsyncAction`·`useLoad`·`useUnsavedGuard`·`useOptimisticToggle`·`usePhotoUpload`. 두 번째 사용처가 생기면 `components/common/`으로 옮기고 원래 쓰던 곳도 바꾼다.
- Tailwind 임의 값(`w-[13px]`) 금지, 디자인 토큰만. 색: 파랑=선택·켜짐, 회색=꺼짐·예정·종료, 빨강=오류·삭제. 버튼은 `Button`의 크기 이름을 쓴다. 누르는 영역 44px 이상.
- 날짜는 연도까지. 새 `page.tsx`는 옆 페이지와 같은 방식(`export const instant = false` 등)을 따른다.
- 등록·수정·삭제 버튼은 `useAsyncAction`으로 처리 중 잠금. 생성 API는 `@Idempotent`(예외: 파트 4의 비밀값이 담긴 응답).
- 새 규칙마다 실패부터 보이는 테스트를 하나 이상 둔다. DB가 필요하면 통합 테스트.
- 문서: `docs/db/schema.md`, `docs/api/*.md`, ADR을 같은 파트 안에서 갱신한다.

### 파트마다 돌릴 검증

```
cd backend  && ./gradlew build
cd backend  && ./gradlew integrationTest     # 로컬 DB 필요
cd frontend && npm run lint && npm run build
```

화면은 API를 가짜로 채운 Playwright 캡처로 1280·768·390 폭에서 시안과 나란히 비교한다. 캡처는 `.playwright-mcp/impl-opt/`에 둔다(커밋 금지).

---

## 파트 1. 메뉴 옵션

시안: `OwnerMenuOptions`, `OwnerMenuOptionEdit`, `OwnerMenuOptionCopy`(1280), `OwnerMobileMenuOptions`, `OwnerMobileMenuOptionEdit`, `OwnerMobileOrderOptions`(390). `CustomerMenuOptionSelect`는 참고만(손님 화면은 이번 범위가 아니다).

### 규칙

| # | 규칙 |
| - | ---- |
| O1 | 메뉴 → 옵션 그룹(맛, 추가 토핑) → 선택지(순한맛, 치즈 가루). 메뉴마다 따로 가진다 |
| O2 | 그룹: 이름 1~30자, 필수 여부, 최대 선택 수. 메뉴당 10개까지. 같은 메뉴 안에서 이름 중복 금지 |
| O3 | 선택지: 이름 1~30자, 추가 금액 0~1,000,000원. 그룹당 1~30개. 같은 그룹 안에서 이름 중복 금지 |
| O4 | 최대 선택 수는 1 이상, 선택지 수 이하. 필수면 최소 1개, 선택이면 최소 0개 |
| O5 | 옵션은 메뉴 저장과 **한 번에** 저장한다. 새 메뉴도 저장 전에 옵션을 넣을 수 있다 |
| O6 | 선택지 품절만 스위치로 바로 바뀐다. 메뉴 저장은 품절 값을 건드리지 않는다. 아직 저장하지 않은 선택지의 스위치는 잠근다 |
| O7 | 지운 그룹·선택지는 행을 지운다. 주문에는 이름·금액을 복사해 두므로 영향이 없다 |
| O8 | 배지 글자: 필수 1개 `필수 · 1개`, 필수 여러 개 `필수 · 1~3개`, 선택 `선택 · 최대 3개` |
| O9 | 필수 그룹의 선택지가 모두 품절이면 손님에게 메뉴가 품절로 보인다 — 손님 화면을 만들 때 적용한다. ADR에만 적는다 |

### V18

- `tb_menu_option_group`: `menu_option_group_id` PK, `menu_id` FK, `option_group_name varchar(30)`, `required_yn`, `max_select_count integer` CHECK ≥ 1, `sort_order`, `created_at`, `updated_at`. `menu_id` 인덱스.
- `tb_menu_option`: `menu_option_id` PK, `menu_option_group_id` FK, `option_name varchar(30)`, `extra_amount bigint` CHECK ≥ 0, `sold_out_yn`, `sort_order`, 일시 2개. 그룹 ID 인덱스.
- `tb_order_item_option`: `order_item_option_id` PK, `order_item_id` FK, `option_group_name`, `option_name`, `extra_amount`, `sort_order`, 일시 2개. 메뉴 옵션 테이블을 참조하지 않는다. `order_item_id` 인덱스.
- `tb_order_item.unit_price`의 뜻을 **옵션 추가 금액을 더한 1개 가격**으로 코멘트에 적는다. 기존 주문은 옵션이 없어 값이 그대로 맞고, 매출 집계(`unit_price * quantity`)도 바꾸지 않는다.
- 이름 중복을 DB UNIQUE로 막지 않는다(순서 교체 저장 때 이름을 맞바꾸면 중간에 위반한다). 서비스가 확인한다.

### 백엔드

- `MenuSaveRequestVo`에 `optionGroups` 추가: `[{ menuOptionGroupId?, optionGroupName, required, maxSelectCount, options: [{ menuOptionId?, optionName, extraAmount }] }]`. 배열 순서가 표시 순서. `null`이면 옵션을 그대로 두고, `[]`이면 모두 지운다. `@Valid`가 안쪽까지 걸리게 한다.
- 저장: 메뉴 행을 쓰기 잠금으로 읽은 뒤 맞춘다(두 탭이 동시에 저장해도 그룹이 두 벌 생기지 않게). ID가 있으면 수정, 없으면 추가, 요청에 없으면 삭제. 그 메뉴에 없는 ID가 오면 `MENU_LIST_CHANGED`. 선택지를 다른 그룹 ID로 옮기는 요청도 같은 오류.
- `MenuItemResponseVo`에 `optionGroups`(선택지에 `soldOut` 포함). 목록 조회의 쿼리 수가 메뉴·그룹 수에 따라 늘지 않아야 한다(지금 있는 쿼리 수 테스트를 넓힌다).
- `PATCH /api/owner/menus/options/{menuOptionId}/sold-out` — 내 가게 메뉴의 선택지가 아니면 404(`MENU_NOT_FOUND`). 삭제된 메뉴도 404. 선택지 Entity에도 `@DynamicUpdate`.
- 주문: `OrderItemEntity`에 옵션 목록, `OrderItemResponseVo`에 `options[{ optionGroupName, optionName, extraAmount }]`. 사장님·운영자 상세 둘 다. 보드·목록 조회의 쿼리 수가 늘지 않게 한다.
- 테스트 주문: 고른 메뉴의 필수 그룹마다 품절이 아닌 첫 선택지 1개를 넣고 `unit_price`에 더한다. 금액은 서버가 계산한다. 필수 그룹이 모두 품절이면 옵션 없이 만든다.

테스트: 추가·수정·삭제·순서, 저장이 품절을 덮지 않음, 다른 가게의 옵션 ID 404, 남의 메뉴의 그룹 ID를 넣은 저장 거부, 검증(이름 중복·최대 수 초과·선택지 0개·금액 음수), `null`과 `[]`의 차이, 목록 쿼리 수, 테스트 주문의 옵션 복사와 합계, 옵션을 지운 뒤에도 지난 주문 상세가 그대로인지, 동시에 두 번 저장.

### 프론트

- `MenuEditForm` 아래에 옵션 영역. PC는 `Dialog`, 모바일은 화면 전체로 옵션을 고친다(주소는 바꾸지 않는다. 뒤로 가기 버튼은 폼으로 돌아온다). "완료"는 폼에만 반영하고 메뉴 "저장"을 눌러야 서버에 간다. 저장하지 않은 옵션 변경도 `useUnsavedGuard`가 잡는다.
- 그룹·선택지 순서는 `DragSortList`를 쓴다(키보드 이동 포함). 선택지 품절은 `useOptimisticToggle`.
- "다른 메뉴에서 가져오기": 이미 불러온 메뉴 목록에서 고른다(새 API 없음). 옵션이 있는 다른 메뉴만 보이고, 이름이 같은 그룹은 잠근다. 가져온 것은 ID 없이 폼에 추가한다. 가져올 메뉴가 없으면 버튼을 숨긴다.
- 오류는 칸 아래 빨간 문구 + `aria-describedby`. 첫 오류 칸으로 포커스.
- `OrderDetailContent`: 메뉴 이름 아래 `맛: 매운맛 +500원`(0원이면 금액 생략). 사장님·운영자 상세에서 같이 보인다.

---

## 파트 2. 시스템 설정과 작업 기록

시안: `AdminSettings`, `AdminAudits`(1280), `AdminMobileSettings`, `AdminMobileAudits`(390). 2차 인증 칸은 파트 4에서 붙인다.

### V19

- `tb_system_setting`: `setting_key varchar(50)` PK(자연키), `setting_name varchar(50)`, `setting_description varchar(200)`, `setting_value varchar(200)`, `updated_by_user_id bigint` FK(처음 값이면 NULL), 일시 2개. 첫 행 `MAIL_DAILY_LIMIT` = `400`.
- `tb_admin_audit_log`(추가 전용, `updated_at` 없음 — 로그인 이력과 같은 방식): `admin_audit_log_id` PK, `admin_user_id` FK, `audit_action varchar(40)`, `target_name varchar(200)`, `audit_detail varchar(500)`, `client_ip varchar(45)`, `created_at`. `created_at` 인덱스.

### 설정 — 새 도메인 `setting`

- 쓸 수 있는 키와 값 검사는 코드의 enum `SystemSettingKey`가 정한다. 화면에 보일 이름·설명은 DB에서 읽는다. 비밀값은 이 테이블에 두지 않는다. 수수료 비율도 넣지 않는다(지난 정산 금액이 바뀐다, ADR 0029).
- `SystemSettingService`: `getInt(key)`, `list()`, `change(key, value)`. 값은 메모리에 저장해 두지 않고 매번 DB에서 읽는다(서버 여러 대, ADR 0007).
- `GET /api/admin/settings`, `PUT /api/admin/settings/{key}`. 모르는 키 404, 범위 밖 값 400. `MAIL_DAILY_LIMIT`는 정수 1~2,000.
- `MailDailyLimit`이 설정을 읽게 바꾸고 `app.mail.campaign.daily-limit`은 yml·`@Value`에서 없앤다. 이 값을 쓰는 다른 곳(화면에 한도를 내려주는 응답 등)도 찾아 같이 바꾼다.

### 작업 기록 — 새 도메인 `audit`

- enum `AuditAction`(한글 이름과 묶음 `ACCOUNT`·`MAIL`·`NOTICE`·`SETTING`): 사장님 등록, 설정 링크 재발송, 계정 정지, 정지 해제, 템플릿 등록·수정·삭제, 메일 보내기, 실패 다시 보내기, 캠페인 삭제, 설정 변경. 공지·2차 인증은 뒤 파트에서 추가한다. 캠페인 초안 저장·미리보기·테스트 발송은 남기지 않는다.
- `AdminAuditService.record(action, targetName, detail)`: 로그인한 운영자와 IP는 이 서비스 한 곳에서 `SecurityContext`·현재 요청으로 구한다. 운영자를 모르면 예외. 로그인 전 단계용으로 `record(adminUserId, clientIp, action, targetName, detail)`도 둔다.
- **바꾸는 작업과 같은 트랜잭션**에서 기록한다(각 ServiceImpl 안에서 호출). 작업이 롤백되면 기록도 없고, 기록이 실패하면 작업도 취소된다. 설정 링크 재발송처럼 컨트롤러가 여러 서비스를 엮는 것은 링크를 발급한 직후 기록한다. 같은 멱등 키 재요청은 기록이 늘지 않는다.
- `detail`에 이메일 전체·링크·토큰·메일 본문을 넣지 않는다. 예: 설정 `400 → 300`, 템플릿 수정 `제목, 본문`(바뀐 항목 이름만), 메일 `24명에게 발송`. 적을 것이 없으면 NULL이고 화면은 `–`. 시안의 정지 사유는 기능이 없으므로 `–`.
- `GET /api/admin/audits?type=&q=&days=&page=`: 로그인 이력 API와 같은 모양(건수 포함, `PageResponseVo`). `q`는 운영자 이름·대상 부분 검색. IP는 `MaskingUtils.maskIp`. 고치거나 지우는 API는 만들지 않는다.

테스트: 작업마다 기록 1건, 실패한 작업은 0건, 멱등 재요청 1건, 이메일·링크가 안 들어감, 사장님 403, 필터·검색(`%`·`_` 글자 포함)·페이지, 한도를 바꾸면 발송 한도에 바로 적용, 범위 밖 값.

### 프론트

- 메뉴: "운영"의 로그인 이력을 새 묶음 "기록·설정"으로 옮기고 작업 기록(`/admin/audits`), 시스템 설정(`/admin/settings`)을 추가. 아이콘 모양은 시안에서 가져온다.
- 작업 기록은 `LoginsPage`와 같은 구성(표 ↔ 모바일 카드).
- 한도 "변경"은 `Dialog` + 숫자 입력. 아래 줄에 `2026-12-22 17:20 · 김운영이 바꿈`, 처음 값이면 `처음 값 그대로예요`. 조사는 `koreanParticle` 사용.

---

## 파트 3. 공지·이벤트

시안: `AdminNotices`, `AdminNoticeEdit`, `OwnerNotice`, `OwnerNoticeEvent`, `OwnerNoticeList`(1280), `AdminMobileNotices`, `AdminMobileNoticeEdit`, `OwnerMobileNotice`, `OwnerMobileNoticeList`(390).

### 규칙

| # | 규칙 |
| - | ---- |
| N1 | 종류 공지/이벤트, 받는 사람 사장님/손님/모두, 게시 기간(시작·끝), 사진 1장(선택), 모달로 띄우기, 중요 공지 |
| N2 | 상태는 저장하지 않고 기간으로 정한다: 예정 → 게시 중 → 종료. 시작 시각 포함, 끝 시각 제외 |
| N3 | 모달은 **사장님 홈(`/owner/home`)에서만** 뜬다. 게시 중 + 모달 켜짐, 중요 공지 → 시작이 최근인 순서로 5개까지 한 창에서 넘겨 본다 |
| N4 | '오늘 하루 보지 않기': 지금 떠 있는 공지 전부를 이 기기에서 서울 시각 자정까지 숨긴다. 그 뒤 새로 올라온 공지는 뜬다 |
| N5 | '닫기'(Esc 포함): 다음 로그인 때까지 숨긴다. 새로 올라온 공지는 뜬다 |
| N6 | 사장님 '공지·이벤트' 목록에는 시작한 공지를 모두 보여 준다(모달 꺼짐·종료 포함). 종료된 것은 회색 `종료` 배지 |
| N7 | 손님용 공지는 저장만 된다. 손님 화면이 아직 없으므로 받는 사람에서 손님·모두를 고르면 "손님 화면에는 아직 보이지 않아요"를 보여 준다 |

### V20 `tb_notice`

`notice_id` PK, `notice_type varchar(20)`(NOTICE·EVENT), `notice_audience varchar(20)`(OWNER·CUSTOMER·ALL), `notice_title varchar(100)`, `body_html text`, `starts_at`, `ends_at`(CHECK 끝 > 시작), `popup_yn`, `important_yn`, `image_attach_file_group_id` FK, `created_by_user_id` FK, `version bigint`, `use_yn`, 일시 2개. `starts_at` 인덱스.

### 백엔드 — 새 도메인 `notice`

- 본문은 **저장할 때 서버에서 정화**한다. 허용: `p h2 strong em u ul ol li br a`, 링크는 `http(s)`만, 글자 정렬만 남긴다. `MailHtmlComposer`와 겹치는 허용 목록·링크 검사는 `global/util`로 빼서 같이 쓰고 메일 결과는 바뀌지 않아야 한다(기존 테스트가 그대로 통과). 링크에는 `target="_blank" rel="noopener noreferrer"`. 정화한 뒤 글자가 없으면 400. 본문 20,000자까지.
- 운영자: `GET /api/admin/notices?status=&page=`(건수 포함), `GET /{id}`, `POST`(`@Idempotent`), `PUT /{id}`(`version`이 다르면 `NOTICE_CHANGED` 409), `DELETE /{id}`(`use_yn='N'`), `PUT /{id}/image`, `DELETE /{id}/image`(연결만 끊는다). 사진은 `FileService`를 메뉴와 같은 방식으로 쓴다.
- 사장님: `GET /api/owner/notices?page=`, `GET /api/owner/notices/popups`. 예정·손님용·삭제된 공지는 어느 쪽에도 나오지 않는다. 사진 ID는 `findActiveFileIds`로 한 번에 찾는다.
- 작업 기록에 공지 등록·수정·삭제 추가.

테스트: `<script>`·`onerror`·`javascript:` 링크 제거, 기간 경계(시작 시각·끝 시각, Clock 고정), 받는 사람 구분, 정렬과 5개 제한, 버전 충돌, 사장님이 운영자 API 403, 손님이 사장님 API 403, 메일 본문 결과가 그대로인지.

### 프론트

- 운영자 `/admin/notices`, `/new`, `/[noticeId]`. 메뉴 "운영" 묶음에 "공지·이벤트". 편집은 `RichTextEditor`(메일 전용 버튼·치환 문자 없이), 날짜는 `datetime-local`(서울 시각으로 보내기), 오른쪽에 미리보기. 768 이하에서는 "미리보기" 버튼 → `Dialog`. 새 공지의 사진은 고른 뒤 저장할 때 함께 올린다(메뉴 사진과 같은 방식).
- 공지 본문을 그리는 공용 컴포넌트 하나를 모달·목록·미리보기가 같이 쓴다. 서버가 정화한 HTML만 넣는다. **미리보기에 편집 중인 값을 넣을 때**도 에디터가 만든 HTML만 쓴다.
- 사장님 모달은 `Dialog`(모바일 바텀시트). 하루 숨김은 `localStorage`, 닫기는 `sessionStorage`에 **회원별로** 숨긴 공지 ID를 둔다. 로그인에 성공하면 닫기 기록을 지운다. 저장소를 못 쓰면(예외) 그냥 뜬다. 넘기기 버튼은 끝에서 잠그고 `1 / 3`은 읽어 준다. 공지 조회가 실패하면 모달만 안 뜨고 홈은 그대로 쓴다. 다른 창이 열려 있으면 겹쳐 띄우지 않는다.
- 사장님 메뉴에 "공지·이벤트"(`/owner/notices`). PC는 목록 + 내용, 모바일은 목록 → 누르면 내용(`Dialog`).

---

## 파트 4. 운영자 2차 인증

시안: `AdminOtpCode`, `AdminOtpCodeError`, `AdminOtpSetup`, `AdminOtpRecoveryCodes`, `AdminOtpRecovery`(1024), `AdminSettingsOtpConfirm`(1280), `AdminMobileOtpSetup`, `AdminMobileOtpCode`(390).

### 규칙

| # | 규칙 |
| - | ---- |
| T1 | 설정 `ADMIN_OTP_ENABLED`, 처음 값 `N`. 꺼져 있으면 로그인은 지금과 똑같다. 대상은 운영자만 |
| T2 | 코드는 TOTP(RFC 6238): SHA-1, 30초, 6자리, 앞뒤 한 칸(±30초)까지 허용. 이미 쓴 시간 칸과 그 이전 코드는 거부 |
| T3 | 켜는 운영자는 자기 인증 앱이 연결돼 있어야 한다. 아니면 서버가 거부한다(`OTP_NOT_REGISTERED` 409). 끌 때는 확인 창만 |
| T4 | 켠 뒤 다른 운영자는 다음 로그인 때 연결한다. 이미 로그인한 세션은 끊지 않는다 |
| T5 | **비밀번호만 맞은 상태는 로그인 성공이 아니다.** 성공 이력을 남기지 않고(실패 횟수가 초기화되면 코드를 무한히 대입할 수 있다) Access·Refresh 쿠키도 주지 않는다 |
| T6 | 코드·복구 코드가 틀리면 `OTP_MISMATCH` 이력을 남기고 비밀번호 실패와 **합쳐서** 5번이면 `LOCK_STARTED`(30분). 잠금 중에는 비밀번호·코드 모두 거부 |
| T7 | 복구 코드 10개, `XXXX-XXXX`(헷갈리는 0·O·1·I·L 제외), 한 번만 보여 주고 한 번만 쓴다. 입력은 대소문자·하이픈·공백 무시 |
| T8 | 복구 코드로 통과하면 바로 새 연결을 해야 로그인된다. 새 연결을 마칠 때까지 **기존 연결은 유지한다**(중간에 그만두면 비밀번호만으로 새로 연결할 수 있게 되는 구멍을 막는다) |
| T9 | 연결이 끝나면 비밀키를 바꾸고 이전 복구 코드를 지운 뒤 10개를 새로 준다. 그 회원의 기존 Refresh 토큰은 모두 폐기한다(T3의 로그인한 채 연결은 제외) |
| T10 | 이미 연결된 운영자는 로그인한 상태에서 다시 연결할 수 없다(탈취한 세션으로 인증 앱을 바꾸는 것 방지). 복구 코드 로그인으로만 바꾼다 |

### V21

- `tb_user_otp`: `user_id` PK·FK, `otp_secret_enc text`(연결 전이면 NULL), `pending_secret_enc text`(연결 중인 새 비밀키), `last_used_step bigint`, `registered_at`, 일시 2개. 비밀키는 AES-256-GCM(`EncryptConverter`).
- `tb_user_otp_recovery_code`: PK, `user_id` FK, `recovery_code_hash varchar(64)`(HMAC-SHA256), `used_yn`, 일시 2개. `(user_id, recovery_code_hash)` UNIQUE.
- `tb_system_setting`에 `ADMIN_OTP_ENABLED` = `N` 추가.
- `tb_user_login_history.failure_reason` 코멘트에 `OTP_MISMATCH` 추가(지금 값 설명을 모두 유지).

### 백엔드 (`auth` 도메인)

- `TotpUtils`(`global/util`): 표준 라이브러리로 코드 계산·비교(상수 시간)·Base32. 외부 라이브러리는 넣지 않는다. RFC 6238·4648의 예시 값으로 테스트한다.
- 비밀번호 통과 뒤의 임시 상태: 서명한 10분짜리 토큰을 `OTP_PENDING` 쿠키(HttpOnly·SameSite=Lax·`/api/auth`)로 준다. 용도 클레임을 따로 두고 **Access 토큰으로는 절대 통과하지 않아야 한다**(테스트 필수. 반대 방향도). 복구 코드 통과 여부는 이 토큰의 클레임에 담는다. 쓸 때마다 계정 상태와 `credentials_changed_at`(토큰 발급 뒤 비밀번호가 바뀌었는지)을 다시 확인한다. 로그인이 끝나면 쿠키를 지운다.
- `POST /api/auth/login` 응답을 `AuthLoginResponseVo { user, otpStep }`로 바꾼다. `otpStep`은 `null`(로그인 완료)·`CODE`·`SETUP`. 2차 인증이 필요하면 `user`는 `null`. 기존 테스트와 화면을 함께 고친다.
- `POST /api/auth/otp/verify { code }`, `/otp/recovery { recoveryCode }`(→ `otpStep: SETUP`), `/otp/setup`(→ `otpauthUri`, `secretKey`), `/otp/setup/confirm { code }`(→ `recoveryCodes`, `user` + 로그인 쿠키). 비로그인 허용, CSRF는 검사. 임시 토큰이 없거나 만료면 `OTP_SESSION_EXPIRED`(401).
- `/otp/setup`은 연결이 없거나 복구 코드로 통과한 토큰일 때만 된다. 아니면 403.
- 설정 화면용: `GET /api/admin/otp`(내 연결 여부), `POST /api/admin/otp/setup`, `/confirm`. 연결이 없을 때만(T10).
- **동시 대입 방지**: 코드·복구 코드 확인은 `tb_user_otp` 행을 쓰기 잠금으로 읽은 뒤 잠금 여부 확인 → 비교 → 실패 기록(`REQUIRES_NEW`) 순서. 같은 코드 두 번 동시 요청은 하나만 성공해야 한다.
- 비밀키·`otpauthUri`·복구 코드가 담긴 응답에는 `@Idempotent`를 붙이지 않는다(응답 본문이 DB에 남는다). 로그에도 남기지 않는다. `toString()` 마스킹.
- 실패 응답은 비밀번호와 같은 방식(`failureCount`, `lockedUntil`). 코드가 틀리면 `OTP_MISMATCH`(401), 첫 실패부터 횟수를 준다.
- 작업 기록: 인증 앱 연결, 복구 코드 로그인, 설정 변경(기존).
- ADR에 적을 것: DB 설정으로 켜고 끄는 이유, 앱 방식(TOTP)을 고른 이유(문자 비용·메일 계정 탈취), 비상시 끄는 SQL 한 줄, 처음 연결 전에는 비밀번호만 아는 사람이 먼저 연결할 수 있다는 한계, QR을 브라우저 안에서 그리는 이유(비밀키를 외부로 보내지 않음).

테스트: 꺼짐이면 기존 흐름 그대로, 켬 → `CODE`이고 로그인 쿠키 없음, 맞는 코드 로그인, 같은 코드 재사용 거부, ±1칸 허용·±2칸 거부, 비밀번호 3번 + 코드 2번 = 잠금, 비밀번호를 다시 맞혀도 횟수가 초기화되지 않음, 임시 토큰으로 `/api/admin/**` 401, 임시 토큰 만료·비밀번호 변경 뒤 거부, 복구 코드 1회용, 복구 후 연결을 그만두면 기존 연결 유지, 연결 안 된 운영자의 켜기 거부, 사장님은 영향 없음, 동시 확인.

### 프론트

- `EmailLoginForm`이 `otpStep`에 따라 같은 `AuthCard` 안에서 단계(코드 → 복구 코드 → 연결 → 복구 코드 보기)를 바꾼다. 단계 화면은 별도 컴포넌트로 나눈다. 새로고침하면 로그인 처음부터.
- 코드 입력은 **입력칸 하나**(`inputMode="numeric"`, `autoComplete="one-time-code"`, 최대 6자리)를 시안의 여섯 칸 모양으로 그린다. 붙여넣기 가능, 6자리가 차면 자동으로 확인, 틀리면 비우고 다시 포커스, 오류는 `role="alert"`.
- QR은 `qrcode.react`(SVG, 브라우저 안에서 그림). 외부 QR 이미지 서비스 금지. 모바일은 "인증 앱 열기"(`otpauth:` 링크)와 키 복사를 먼저 보여 준다.
- 복구 코드는 저장했다는 체크 전까지 "완료"를 잠근다. "파일로 받기"는 `downloadBlob`.
- 설정 화면: 켜기 → 연결돼 있으면 확인 창, 아니면 시안의 확인 창 → 연결 → 복구 코드 → 설정 켜짐. 끄기는 확인 창.
- 로그인 이력 화면의 실패 사유에 `OTP_MISMATCH` = "2차 인증 코드 틀림" 추가.

---

## 이번에 하지 않는 것

손님 옵션 선택·장바구니, 손님 공지, 사장님 2차 인증, 문자·메일 인증, 공지 조회 수, 작업 기록 내려받기, 운영자 가게 상세의 옵션 표시.
