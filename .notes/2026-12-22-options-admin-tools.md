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
| 5 | 공지 첨부파일 + 읽음 표시 | V22 | 0034 |
| 6 | 운영자 자동 로그아웃 + 비밀번호 90일 안내 | V23 | 0035 |
| 7 | 공통 코드 관리 | V24 | 0036 |
| 8 | 운영자 권한·메뉴 관리 | V25 | 0037 |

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
| T2 | 코드는 TOTP(RFC 6238): SHA-1, 30초, 6자리, 앞뒤 한 칸(±30초)까지 허용. 칸 길이는 60초로 바꾸지 않는다 — `period` 값을 무시하는 인증 앱에서 로그인이 안 될 수 있다(2026-12-22 사용자 확인). 이미 쓴 시간 칸과 그 이전 코드는 거부 |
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

## 파트 5. 공지 첨부파일 · 읽음 표시

2026-12-22 사용자 승인. 시안은 `.playwright-mcp/mock-nfile/`: `AdminNoticeEditFiles`, `AdminNoticeEditFilesError`, `OwnerNoticeFiles`, `OwnerNoticeListFiles`(1280), `AdminMobileNoticeEditFiles`, `OwnerMobileNoticeFiles`, `OwnerMobileNoticeListFiles`(390). 읽음 표시 시안은 `.playwright-mcp/mock-nread/`: `OwnerNoticeListUnread`, `OwnerHomeNoticeUnread`(1280), `OwnerMobileNoticeListUnread`(390). 파트 4가 끝난 코드 위에서 만든다.

### 규칙

| # | 규칙 |
| - | ---- |
| F1 | 공지 하나에 5개, 하나에 10MB까지. 개수는 동시에 올려도 넘지 않는다 |
| F2 | `pdf` `hwp` `hwpx` `xlsx` `docx` `pptx` `jpg` `jpeg` `png`만 받는다. 매크로가 든 문서(`vbaProject.bin`)는 거절한다 |
| F3 | 확장자와 **파일 내용**이 모두 맞아야 한다. 이름만 바꾼 파일은 거절한다 |
| F4 | 못 올리는 파일은 그 파일만 빼고 이유를 보여 준다. 나머지는 목록에 남는다 |
| F5 | 고르기·빼기는 저장을 눌러야 반영된다 |
| F6 | 로그인한 사장님·운영자만 내려받는다. 사장님은 **지금 목록에서 볼 수 있는 공지**(시작됨, 받는 사람이 사장님·모두, 삭제 안 됨)의 파일만 받는다. 아니면 404 |
| F7 | 로그인 없이 열리는 `/api/files/{id}`로는 첨부파일을 **절대** 받을 수 없다 |
| F8 | 사장님 목록에서 첨부가 있는 공지는 날짜 옆에 클립을 보여 준다 |

| # | 읽음 표시 규칙 |
| - | -------------- |
| R1 | 안 읽음 = 제목 앞 파란 점 + 굵은 제목. 읽음 = 점 없음 + 보통 굵기의 회색 제목 |
| R2 | 내용이 화면에 보이면 읽음이다. 목록에서 열었을 때(PC에서 처음 저절로 열린 공지 포함)와 홈 공지 모달에서 보인 장이 같다. 모달에서 넘겨 보지 않은 장은 안 읽음으로 남는다 |
| R3 | 읽음은 계정에 저장한다. 기기가 달라도 같다 |
| R4 | 왼쪽 메뉴 "공지·이벤트" 옆에 안 읽은 수. 0이면 숨긴다. 접힌 메뉴·모바일 서랍도 주문 접수 숫자와 같은 모양 |
| R5 | 끝난 공지는 안 읽음으로 세지도, 점을 찍지도 않는다. 예정·삭제·손님용 공지도 세지 않는다 |
| R6 | 운영자가 내용을 고쳐도 읽음은 그대로다. "오늘 하루 보지 않기"와 모달을 띄우는 기준은 바꾸지 않는다 |
| R7 | "모두 읽음으로 표시"는 안 읽은 공지가 있을 때만 보인다 |

### V22

- `tb_attach_file_group`에 `public_yn char(1) NOT NULL DEFAULT 'Y'`(Y·N CHECK) — 로그인 없이 볼 수 있는 묶음인지. 지금까지의 사진 묶음은 `Y`, 공지 첨부 묶음은 `N`.
- `tb_notice`에 `attach_file_group_id bigint NULL` + FK. `COMMENT ON` 필수.
- `tb_notice_read`: `notice_id`·`user_id`(함께 PK, 각각 FK), `read_at timestamptz NOT NULL DEFAULT now()`. 쌓기만 하는 이력이라 `updated_at`은 두지 않고 `schema.md`의 예외 목록에 더한다. `user_id` 인덱스.

### 백엔드

- `FileService.loadFile`(공개 조회)은 `public_yn='Y'` 묶음의 파일만 찾는다(F7). 첨부한 jpg·png도 원본 그대로 저장하므로 content type으로 구분하면 안 된다.
- `FileService`에 비공개 묶음 만들기, 파일 추가(최대 개수), 파일 빼기, 묶음 여러 개의 파일 목록, 묶음 안의 파일 1건 읽기를 더한다. 추가·빼기·읽기는 모두 **묶음 ID와 파일 ID가 함께 맞을 때만** 한다. 디스크 저장은 트랜잭션 밖, DB 저장 실패 시 파일을 지우는 기존 순서를 따른다. 개수 검사는 묶음 행을 잠그고 한다(F1). `sort_order`는 마지막 + 1.
- 공지에 묶음이 없으면 **공지 행을 잠근 짧은 트랜잭션**에서 만들어 연결한 뒤 파일을 추가한다. 같은 클래스 안의 `@Transactional` 호출은 적용되지 않으므로 `AttachFileWriter`처럼 별도 컴포넌트로 뺀다. 새 컬럼도 사진처럼 `@OptimisticLock(excluded = true)`.
- 형식 검사는 새 컴포넌트 한 곳에 둔다. 응답의 content type도 여기서 정한 확장자별 고정 값만 쓴다(브라우저가 보낸 값은 쓰지 않는다).
    - `pdf`: `%PDF-`로 시작. `jpg`·`png`: `ImageIO`가 판별한 형식이 확장자와 같음(디코딩하지 않는다).
    - `hwp`: POI `POIFSFileSystem`으로 열어 `FileHeader` 스트림이 `HWP Document File`로 시작(이름만 바꾼 `doc`·`xls`를 거른다).
    - `xlsx`·`docx`·`pptx`·`hwpx`: 압축을 풀지 않고 항목 이름만 본다(압축 폭탄 방지). 각각 `xl/workbook.xml`·`word/document.xml`·`ppt/presentation.xml`이 있어야 하고, `hwpx`는 `mimetype` 항목이 `application/hwp+zip`(읽는 길이를 제한). 이름이 `vbaProject.bin`으로 끝나는 항목이 있으면 거절.
- 원본 이름은 경로·제어 문자·방향 바꿈 문자를 빼고 확장자를 살려 100자 안으로 줄인다. 저장 이름은 UUID.
- 전체 업로드 한도를 `max-file-size: 10MB`, `max-request-size: 11MB`로 올린다. 그래서 **사진과 캠페인 대상자 엑셀은 5MB를 코드에서 따로 막아야 한다**(지금은 이 설정에만 기대고 있다). `MaxUploadSizeExceededException`의 문구 "5MB 이하 사진만"도 맞는 말로 바꾼다. `MultipartFile`을 받는 곳을 모두 찾아 확인한다.
- API: `POST /api/admin/notices/{id}/files`(한 번에 1개, `@Idempotent`가 파일 요청에도 맞는지 확인하고 안 맞으면 붙이지 않는다), `DELETE /api/admin/notices/{id}/files/{fileId}`, `GET /api/admin/notices/{id}/files/{fileId}`, `GET /api/owner/notices/{id}/files/{fileId}`.
- 내려받기 응답: `Content-Disposition: attachment`(UTF-8 이름), `X-Content-Type-Options: nosniff`, `Cache-Control: no-store`. `ExcelDownload`와 겹치면 `global`의 공용 하나로 합친다.
- 운영자 상세·사장님 목록·모달 응답에 `files: [{attachFileId, fileName, fileSize}]`. 목록은 공지마다 조회하지 않고 한 번에 읽는다.
- 읽음: 사장님 목록·모달 응답에 `unread`(시작됐고 끝나지 않았고 읽은 기록이 없음). `GET /api/owner/notices/unread-count`, `PUT /api/owner/notices/{id}/read`, `PUT /api/owner/notices/read-all`. 읽음 저장은 두 번 와도 오류 없이 한 줄이어야 한다(`ON CONFLICT DO NOTHING`). 사장님이 볼 수 없는 공지는 404. "볼 수 있는 공지" 조건은 목록·내려받기·읽음이 한 곳을 같이 쓴다. 안 읽은 수는 DB에서 센다. 작업 기록은 남기지 않는다.
- 작업 기록: 추가·빼기를 남기되 **파일 이름은 적지 않는다**(원본 이름은 암호화 대상, ADR 0010). 파일 이름을 로그에도 남기지 않는다.
- ADR 0034: 공개 사진과 비공개 첨부를 묶음 단위로 나누는 이유, 허용 형식, 바이러스 검사를 하지 않는 위험(올리는 사람이 운영자뿐이고 내려받기만 허용).

테스트: 공개 주소로 첨부 요청 404(jpg 첨부도), 기존 사진은 그대로 열림, 예정·삭제·손님용 공지 파일을 사장님이 요청하면 404, 다른 공지의 파일 ID를 섞으면 404, 비로그인 401·사장님이 운영자 주소 403, 형식별 통과와 이름만 바꾼 exe·zip·xls→hwp·매크로 xlsx→거절, 6번째 거절과 **동시 추가 때 5개 유지**, 10MB 초과, 사진·엑셀 5MB 유지, 한글 이름 헤더, 뺀 파일 404, 첨부 뒤에도 편집 중인 화면의 저장이 충돌하지 않음. 읽음: 같은 공지를 두 번·동시에 읽어도 한 줄, 다른 사장님의 읽음과 섞이지 않음, 끝난·예정·삭제·손님용 공지는 세지 않음, 볼 수 없는 공지 읽음 404, 모두 읽음 뒤 0, 내용 수정 뒤에도 읽음 유지.

### 프론트

- 저장 순서: 공지 저장 → 뺀 파일 지우기 → 고른 파일 하나씩 올리기. 새 공지도 저장 전에 고를 수 있다. 일부만 실패하면 저장된 공지는 유지하고 **실패한 파일만 목록에 남겨** 이유와 함께 다시 저장할 수 있게 한다. 다시 저장할 때 이미 올린 파일을 또 올리지 않는다.
- 고를 때 확장자·크기·개수를 먼저 검사한다(서버가 최종 판단). 고르거나 뺀 것도 `useUnsavedGuard` 대상이다. 같은 파일을 뺐다가 다시 고를 수 있게 input 값을 비운다.
- 파일 줄은 공용 컴포넌트 하나로 만들어 편집(빼기)·보기(내려받기)에 함께 쓴다. 긴 이름은 말줄임, 버튼의 읽어 주는 이름에 파일 이름을 넣는다. 오류는 `role="alert"`.
- 내려받기는 토큰 재발급을 거치도록 `client.ts`로 받아 `downloadBlob`을 쓴다. 처리 중 잠금, 실패하면 토스트. 운영자 미리보기의 파일 줄은 눌리지 않는다.
- 읽음 저장은 화면을 막지 않는다. 먼저 화면의 점과 숫자를 바꾸고 뒤에서 저장하며, 실패하면 조용히 두고 다음에 불러올 때 서버 값으로 맞춘다. 창이 떠 있을 때 다시 그려져도 같은 공지를 여러 번 보내지 않는다.
- 안 읽은 수는 주문 접수 숫자가 쓰는 방식을 먼저 보고 맞춘다. 들어올 때·창으로 돌아올 때 다시 읽고, 읽은 뒤 바로 줄인다. 계속 반복해서 묻지 않는다. 숫자의 읽어 주는 이름은 "안 읽은 공지 N개", 점은 "안 읽음".
- 캡처는 `.playwright-mcp/impl-nfile/`. `docs/design/screens.md`에 첨부 시안 7장과 읽음 시안 3장을 더한다.

---

## 파트 6. 운영자 자동 로그아웃 · 비밀번호 90일 안내

2026-12-22 사용자 승인. 시안은 `.playwright-mcp/mock-idle/`: `AdminIdleWarning`, `AdminSettingsIdle`, `AdminSettingsIdleEdit`, `OwnerPasswordSoon`, `OwnerPasswordOver`(1280), `AdminLoginIdle`, `OwnerPasswordLater`(1024), `AdminMobileIdleWarning`, `AdminMobileSettingsIdle`, `OwnerMobilePasswordOver`(390). 파트 5가 끝난 코드 위에서 만든다.

### 규칙 — 자동 로그아웃

| # | 규칙 |
| - | ---- |
| I1 | 운영자만. 사장님·손님의 로그인 유지(마지막 사용부터 14일)는 그대로다 |
| I2 | 기준 시간은 설정 `ADMIN_IDLE_MINUTES`, 처음 값 60분, 10~480분. 바꾸면 작업 기록에 남는다 |
| I3 | 사용으로 치는 것은 **클릭·입력·스크롤**뿐이다. 화면이 스스로 보내는 요청(캠페인 결과 새로고침 등)은 사용이 아니다 |
| I4 | 1분 전에 창을 띄운다. "계속 사용하기"를 눌러야 연장되고, 창 밖 클릭·Esc로는 연장되지 않는다. 다른 탭에서 쓰면 창이 닫힌다 |
| I5 | 탭끼리 마지막 사용 시각을 함께 쓴다 |
| I6 | 잠자기에서 깨어났을 때 시간이 지났으면 바로 로그아웃한다. 깨어난 뒤의 첫 클릭이 사용 시각을 되살리면 안 된다 |
| I7 | 서버도 막는다. 브라우저를 닫고 기준 시간이 지난 뒤 다시 열면 로그인부터 한다 |

### 규칙 — 비밀번호 90일

| # | 규칙 |
| - | ---- |
| P1 | 로그인한 채로 90일이 지나면 막지 않는다. 재발급(refresh)해도 막지 않는다 |
| P2 | 90일이 지난 뒤 **새로 로그인**하면 바꿀 때까지 막는다. 이 상태는 **재발급해도 풀리지 않아야 한다** |
| P3 | 처음 받은 비밀번호(INITIAL)는 지금처럼 로그인·재발급 모두 막는다 |
| P4 | 사장님 홈에만 안내한다. 7일 전부터 남은 날, 지난 뒤에는 "90일이 지났어요". 주문 접수 화면에는 없다 |
| P5 | 서버의 막는 규칙(P1~P3)은 운영자도 같다. 안내 배너는 사장님 홈에만 있다 |

### V23

- `tb_refresh_token`에 `last_active_at timestamptz NOT NULL DEFAULT now()`, `password_expired_yn char(1) NOT NULL DEFAULT 'N'`(`revoked_yn`과 같은 Y·N CHECK) 추가. `COMMENT ON` 필수.
- `tb_system_setting`에 `ADMIN_IDLE_MINUTES` = `60` 추가. 이름·설명은 시안 문구.

### 백엔드

- 세션 값은 Refresh 토큰 행에 두고 **재발급할 때 새 행으로 그대로 옮긴다**. `last_active_at`은 로그인할 때 현재 시각, `password_expired_yn`은 로그인할 때 EXPIRED면 `Y`. 비밀번호를 바꾸면 새 세션이라 `N`.
- 파트 4의 2차 인증을 거친 로그인도 같은 발급 메서드를 쓴다. 두 경로 모두 테스트한다.
- `pwd_change` 클레임 = INITIAL이거나 이 세션의 `password_expired_yn='Y'`.
- 응답의 `passwordChangeReason`은 **막아야 할 때만** 값이 있다(지금 화면이 이 값으로 강제 이동한다). `/me`는 Access 토큰의 클레임을 기준으로 한다. 안내용으로 `passwordExpiresAt`(비밀번호 변경 일시 + 90일, 비밀번호가 없는 회원은 null)을 추가한다. 90일 계산은 `PasswordChangeReason` 한 곳에만 둔다.
- 운영자의 재발급: `last_active_at + 기준 시간 + 여유 2분`이 지났으면 그 토큰을 폐기하고 `SESSION_IDLE`(401). 여유는 화면이 사용 시각을 최대 1분 늦게 알리기 때문이다. `refresh()`의 `noRollbackFor`와 재사용 감지 순서를 깨지 않는다.
- **운영자 Access 토큰의 만료는 `min(30분, last_active_at + 기준 시간 + 여유 - 지금)`**. 이렇게 하면 요청마다 DB를 보지 않고도 시간이 지난 토큰이 저절로 막힌다. 쿠키 수명도 맞춘다.
- `POST /api/auth/activity`(운영자만, CSRF 검사): 내 활성 Refresh 토큰의 `last_active_at`을 **조건부 UPDATE 한 번**(본인·미폐기·미만료·기준 시간 안)으로 갱신하고 Access 토큰만 새로 준다. Refresh 토큰은 바꾸지 않는다. 갱신된 행이 없으면 401. 응답은 `idleMinutes`. `@Idempotent`를 붙이지 않는다.
- 정지된 운영자·바뀐 비밀번호는 activity로도 살아나지 않아야 한다(기존 검사를 그대로 거친다). `pwd_change`가 참인 세션은 activity 뒤에도 참이다.
- ADR 0035: 요청 횟수가 아니라 실제 사용으로 재는 이유, Access 토큰 만료를 줄여 막는 이유, 90일 만료를 로그인할 때만 적용하는 이유(장사 중 끊김 방지)와 받아들이는 위험, 이전 로그인 보안 결정(ADR 0020) 중 바뀌는 부분.

테스트(Clock 고정): 기준 시간 직전 재발급 성공·지난 뒤 `SESSION_IDLE`, activity 없이 재발급만 반복하면 시간이 늘지 않음, activity 뒤 연장, 만료된 뒤 activity 거부, 운영자 Access 만료 단축, 설정 변경 반영과 9·481 거부, 사장님은 기준 시간이 지나도 재발급·사장님의 activity 403, 로그인 중 90일 경과 뒤 재발급해도 통과, 만료 뒤 새 로그인은 막히고 **재발급해도 계속 막힘**, INITIAL 유지, 변경 뒤 풀림, 폐기된 토큰·정지 계정의 activity 거부, 2차 인증 켬/끔 두 경로.

### 프론트

- `useIdleLogout` 훅 + 경고 창을 `AdminLayout`의 `(main)`에서만 쓴다. 들어올 때 activity를 한 번 보내 기준 시간을 받고, 성공한 뒤에만 사용 시각을 지금으로 적는다.
- 마지막 사용 시각은 `localStorage`에 둔다(1초에 한 번까지만 쓰기). 쓸 수 없으면 그 탭의 메모리로만 동작한다. 남은 시간은 타이머 횟수가 아니라 **시각 차이**로 계산하고 `visibilitychange`·`focus`에서도 확인한다.
- 사용을 기록하기 **전에** 이미 지났는지 먼저 확인한다(I6). 경고 창이 떠 있는 동안은 이 탭의 클릭·입력·스크롤을 기록하지 않는다. 로그아웃 직전에 다른 탭의 시각을 한 번 더 읽는다.
- 사용이 있었으면 activity를 1분에 한 번까지만 보낸다(탭 전체 합쳐). 사용이 없으면 보내지 않는다. "계속 사용하기"는 바로 보내고, 실패하면 창을 닫지 않고 오류를 보여 준다. 네트워크 오류로 바로 로그아웃시키지는 않는다.
- 시간이 지나면 로그아웃 API → `/admin/login?reason=idle`. API가 실패해도 이동한다. 서버가 `SESSION_IDLE`을 준 경우도 같은 주소로 보낸다(`client.ts`의 재발급 결과에 이유를 담는다). 로그인 화면은 시안의 안내를 보여 주고, `reason`은 정해진 값만 인정한다. 자동 로그아웃 이동은 `useUnsavedGuard`의 확인 창에 막히지 않아야 한다.
- 경고 창은 공용 `Dialog`. 남은 초는 매초 읽지 않게 하고(`aria-live`는 창이 뜰 때와 10초 남았을 때만), 처음 포커스는 "계속 사용하기".
- 설정 화면 "보안" 카드에 자동 로그아웃 시간. `MailLimitDialog`를 숫자 설정 공용 창으로 바꿔 같이 쓴다.
- 사장님 홈 배너는 `NoticeBox`를 먼저 검토한다. 공지 모달(파트 3)과 함께 떠도 배너는 본문에 그대로 있다. 남은 날은 서울 날짜 기준.
- 비밀번호 화면(`PasswordChangeForm`)은 막힌 상태가 아니면 시안 `OwnerPasswordLater`대로 "나중에"로 홈에 돌아갈 수 있다. 막힌 상태의 모양은 바꾸지 않는다.

확인: Playwright 시계 기능으로 1분 전 창, 초 줄어듦, 계속 사용, 시간 지남, 두 탭 공유, 깨어난 뒤 첫 클릭을 확인한다. 캡처는 `impl-idle/`에 두고 시안과 비교한다. `docs/design/screens.md`의 "승인 대기" 두 줄을 "승인"으로 바꾼다.

---

## 파트 7. 공통 코드 관리

2026-12-22 사용자 승인. 시안은 `.playwright-mcp/mock-csearch/`: `AdminCodes`, `AdminCodeAdd`, `AdminCodesSearchEmpty`(1280), `AdminMobileCodes`, `AdminMobileCodeItems`(390). 규칙 메모 `aCodeRule`. 파트 6이 끝난 코드 위에서 만든다.

### 규칙

| # | 규칙 |
| - | ---- |
| C1 | 관리 대상은 화면에서 고르는 이름 목록뿐이다: `STORE_CATEGORY`, `REJECT_REASON`, `CANCEL_REASON`. 권한 목록과 주문·결제 상태는 넣지 않는다 |
| C2 | 항목은 추가, 이름 변경, 순서 변경, 사용·사용 안 함만 한다. 삭제와 묶음 추가는 없다 |
| C3 | 코드 값은 추가할 때만 정한다. `^[A-Z][A-Z0-9_]{0,29}$`, 묶음 안에서 중복이면 "이미 있는 코드 값이에요". 이름은 앞뒤 공백을 지우고 1~50자 |
| C4 | 사용하지 않는 항목은 새로 고를 수 없다. **이미 고른 가게와 지난 주문에는 이름이 그대로 보인다** |
| C5 | 묶음마다 사용 중인 항목이 하나는 남아야 한다. 동시에 꺼도 지켜야 하므로 묶음 행을 잠그고 센다 |
| C6 | 추가와 이름은 저장을 눌러야, 순서와 사용 여부는 바로 바뀐다. 모두 작업 기록에 남긴다 |
| C7 | 그룹은 페이지로 나누지 않는다. 왼쪽 위 검색창으로 그룹 이름·코드를 찾고(대소문자 구분 없음), 많으면 왼쪽 목록만 스크롤한다. 오른쪽에는 **왼쪽 목록에 보이는 그룹만** 연다. 고른 그룹이 검색 결과에 없으면 오른쪽에 "왼쪽에서 그룹을 골라 주세요", 결과가 하나도 없으면 `AdminCodesSearchEmpty`를 보인다. 검색어를 지우면 고른 그룹이 다시 열린다. 항목도 순서를 끌어서 바꾸므로 페이지로 나누지 않는다 |

### 지금 코드에서 C4가 깨지는 곳 (먼저 실패하는 테스트로 확인)

- `CancelReasonLabels.find`가 사용 중인 코드만 찾아서, 사유를 끄면 지난 주문의 사유가 null이 된다.
- `GET /api/codes/{groupCode}`가 사용 중인 코드만 주고 운영자 화면 세 곳(`StoresPage`, `StoreAdminDetailView`, `OwnerDetailView`)이 이것으로 분류 이름을 찾는다. 끈 분류의 이름이 사라진다.
- `StoreServiceImpl.validateCategories`가 고른 분류 전부를 검사해서, 끈 분류를 가진 가게는 다른 정보를 고쳐도 저장되지 않는다. **새로 더한 분류만** 사용 중인지 검사하고 이미 가진 분류는 통과시킨다.

### V24

- `tb_code`, `tb_code_group`에 컬럼을 더하지 않는다. `tb_admin_audit`의 작업 종류에 CHECK가 있으면 새 종류를 더하고, 없으면 V24를 만들지 않고 파트 8이 V24를 쓴다.

### 백엔드 (`code` 도메인)

- `CodeResponseVo`에 `use`를 더하고 `GET /api/codes/{groupCode}`는 끈 항목까지 준다. 고르는 화면이 `use`로 거른다. 새로 고를 수 있는지는 서버의 `isActiveCode`가 계속 막는다.
- `CodeAdminApiController` `/api/admin/codes`: `GET`(묶음과 항목 수), `POST /{groupCode}`(`@Idempotent`), `PATCH /{groupCode}/{code}`(이름·사용 여부), `PUT /{groupCode}/order`(전체 순서. 빠지거나 모르는 코드가 있으면 거절. 메뉴 분류 순서와 같은 방식, ADR 0027).
- 작업 기록: `CODE_CREATE`, `CODE_UPDATE`(이름·사용 여부·순서). 묶음은 `SETTING`. 상세에는 바뀐 이름을 "전 → 후"로 적는다.
- `CodeEntity`의 "운영자 화면이 없어 조회만 한다" 주석을 고친다.
- ADR 0036: 권한과 상태값을 공통 코드에 넣지 않는 이유, 삭제 대신 사용 안 함을 쓰는 이유. ADR 0005와의 관계를 적는다.

테스트: C4 세 곳, C3 형식·중복, C5(두 요청이 마지막 두 항목을 동시에 끄기), 순서 목록이 어긋난 요청, 사장님·비로그인 차단, 작업 기록.

### 프론트

- `/admin/codes`(PC·태블릿은 왼쪽 묶음 + 오른쪽 항목, 묶음은 `?group=`), 모바일은 `/admin/codes/{groupCode}`. 메뉴는 "작업 기록" 아래 "공통 코드".
- 그룹 검색은 한 번에 받은 목록을 화면에서 거른다(서버 검색 없음). 공용 `SearchField`를 쓴다.
- 순서는 `DragSortList`, 사용 여부는 `useOptimisticToggle`, 추가·이름 변경은 `Dialog` + `useAsyncAction`.
- `useCodes`를 쓰는 고르는 화면(`StoreForm`, `RejectDialog`)은 사용 중인 항목만 보인다. `StoreForm`은 이미 고른 항목이 꺼져 있으면 고른 상태로 보여 주되 해제하면 다시 고를 수 없다.

---

## 파트 8. 운영자 권한 · 메뉴 관리

2026-12-22 사용자 승인. 시안은 `.playwright-mcp/mock-level/`: `AdminStaff`, `AdminStaffRegister`, `AdminStaffDetail`, `AdminStaffInvited`, `AdminStaffSuspended`, `AdminStaffScoped`, `AdminRoles`, `AdminRoleDeleteBlocked`, `AdminMenus`, `AdminMenuRename`, `AdminNoPermission`(1280), `AdminMobileStaff`, `AdminMobileStaffDetail`, `AdminMobileRoles`, `AdminMobileRoleEdit`, `AdminMobileMenus`(390). 규칙 메모 `aRoleRule`. `mock-role/`과 `mock-code/`의 권한 그림은 레벨이 들어가기 전 것이므로 보지 않는다.

### 규칙

| # | 규칙 |
| - | ---- |
| M1 | 운영자는 권한을 하나 가진다. 권한은 레벨과 쓸 수 있는 메뉴를 가진다. 보기·수정은 나누지 않는다 |
| M2 | 마스터는 모든 메뉴를 쓴다. 이름·메뉴를 고치거나 지울 수 없다. 지금 있는 운영자는 모두 마스터가 된다 |
| M3 | 시스템 설정과 운영자·권한의 메뉴 탭은 마스터만 쓴다. 운영자·권한은 다른 권한에도 줄 수 있다. 두 메뉴는 숨길 수 없다 |
| M4 | **서버가 막는다.** 메뉴를 숨기는 것은 보기 좋게 하는 것일 뿐이다. 권한을 바꾸면 다시 로그인하지 않아도 다음 요청부터 적용된다 |
| M5 | 이용 중인 마스터가 한 명은 남아야 한다. 자기 계정의 권한 변경·정지는 할 수 없다 |
| M6 | 쓰는 운영자가 있는 권한은 지울 수 없다. 권한 이름은 1~20자, 중복 불가, 메뉴를 하나 이상 고른다 |
| M7 | 메뉴는 이름(1~20자), 순서, 사용 여부만 바꾼다. 메뉴 추가는 화면을 개발할 때 마이그레이션으로 한다. 숨긴 메뉴는 마스터도 못 쓴다 |
| M8 | 2차 인증을 켜면 권한과 관계없이 **모든 운영자**에게 적용된다. 사장님·손님은 대상이 아니다. 켜고 끄기는 마스터만 한다 |
| M9 | 운영자 등록은 사장님처럼 비밀번호 설정 링크를 메일로 보낸다. 목록의 이메일은 가린다 |
| L1 | 레벨은 숫자가 작을수록 높다. 1은 마스터만 쓰고 나머지는 2~5다. 여러 권한이 같은 레벨을 쓸 수 있다 |
| L2 | 볼 수 있는 운영자 = **나와 같은 권한 + 나보다 레벨 숫자가 큰 권한**. 레벨이 같은 다른 권한은 보이지 않는다. 마스터는 모두 본다 |
| L3 | L2는 운영자가 나오는 모든 곳에 적용한다: 운영자 목록·상세·개수, 권한 목록과 권한 고르기, 작업 기록(작업한 운영자와 대상 운영자), 로그인 이력(운영자 계정의 기록) |
| L4 | 등록, 권한 변경, 정지, 권한 만들기·수정·삭제는 **나보다 낮은 레벨만** 할 수 있다. 같은 권한은 보기만 한다. 마스터는 다른 마스터도 바꿀 수 있다(M5는 지킨다) |
| L5 | 자기가 쓸 수 있는 메뉴만 다른 권한에 줄 수 있다. 권한의 레벨도 나보다 낮게만 정할 수 있다 |
| L6 | 볼 수 없는 운영자·권한을 주소나 API로 열면 404다. 있다는 사실도 알리지 않는다 |

### V25

- `tb_admin_menu_group`(코드, 이름, 순서), `tb_admin_menu`(`menu_code` PK, 묶음, 이름, 순서, `use_yn`, `master_only_yn`), `tb_admin_role`(이름 UK, `role_level` 1~5, `master_yn`, CHECK `(role_level = 1) = (master_yn = 'Y')`), `tb_admin_role_menu`(권한·메뉴 복합 PK, FK). 모두 `COMMENT ON`.
- `tb_user.admin_role_id` FK + 인덱스. 기존 `ADMIN`을 마스터로 채운 뒤 CHECK `(user_role = 'ADMIN') = (admin_role_id IS NOT NULL)`.
- 처음 값: 지금 메뉴 9개(공통 코드 포함)와 운영자·권한, 권한은 마스터(1), "운영 관리자"(2, 시스템 설정을 뺀 9개), "일반 운영자"(3, 시안의 메뉴 6개). "정산 담당"은 시안의 예시라 넣지 않는다.
- 메일 템플릿 `ADMIN_PASSWORD_SETUP` 추가.
- **서버를 옛 jar로 되돌리면** `ADMIN_EMAIL`로 새 운영자를 만드는 부분이 CHECK에 걸린다. 적용한 뒤에는 새 jar만 쓴다.

### 백엔드

- 새 도메인 `adminrole`. API와 메뉴의 연결은 코드에 둔다: 컨트롤러에 `@RequireMenu(AdminMenu.NOTICE)`. 모든 운영자가 쓰는 API는 `@AnyAdmin`.
- `HandlerInterceptor`가 `/api/admin/**`마다 검사한다. **표시가 없는 API는 거절한다**(깜빡 빠뜨려도 열리지 않게). `IdempotencyInterceptor`보다 먼저 돌아야 한다. 운영자의 권한과 메뉴는 요청마다 쿼리 한 번으로 읽고 캐시하지 않는다.
- 모든 `/api/admin/**` 메서드에 둘 중 하나가 있는지 `RequestMappingHandlerMapping`으로 훑는 테스트를 둔다.
- L2 조건은 한 곳(`AdminScope`: 내 권한 id와 레벨)에 두고 `<sql>` 조각 하나로 목록·개수·작업 기록·로그인 이력 쿼리에 같이 쓴다. 화면에서 거르지 않는다. 로그인 이력에서 없는 이메일로 시도한 기록은 회원이 없으므로 지금처럼 보인다.
- L4·L5는 저장하는 트랜잭션 안에서 **지금 DB의 내 권한**으로 다시 확인한다. 바꾸기 전 권한과 바꾼 뒤 권한을 둘 다 검사한다.
- 화면이 다른 메뉴의 API를 부르는지 먼저 찾는다(예: 가게 조회 화면이 사장님 API를 부르는 경우). 있으면 여러 메뉴 중 하나면 되도록 표시한다. `AdminOtpApiController`는 시스템 설정이다.
- 오류 코드 `MENU_FORBIDDEN`(403)을 새로 둔다. 화면이 일반 403과 구분한다.
- API: `GET /api/admin/me/menus`(`@AnyAdmin`), `/api/admin/staff`(목록·등록·상세·권한 변경·정지·정지 해제·링크 재발송), `/api/admin/roles`(목록·생성·수정·삭제), `/api/admin/menus`(목록·이름·사용 여부·순서).
- M5는 마스터 권한 행을 `FOR UPDATE`로 잠그고 센다(두 마스터가 서로를 동시에 내리는 경우). M6의 삭제도 권한 행을 잠근다. 운영자에게 권한을 줄 때 같은 행을 잠가 삭제와 겹치지 않게 한다.
- 정지는 사장님 정지와 같은 처리(세션·토큰 즉시 끊기)를 공용으로 쓴다. 지금 `UserServiceImpl`의 대상 검사가 사장님만 허용하므로 대상 역할을 받게 바꾸되, **사장님 관리 API로 운영자를, 운영자 API로 사장님을 건드릴 수 없어야 한다**.
- 비밀번호 설정 링크도 역할에 맞는 주소로 보낸다(`/admin/password/setup`).
- `createAdminIfAbsent`는 마스터로 만든다.
- 작업 기록: `ADMIN_REGISTER`, `ADMIN_ROLE_CHANGE`, `ROLE_CREATE`, `ROLE_UPDATE`, `ROLE_DELETE`, `MENU_CHANGE`. 운영자 정지·해제는 기존 종류를 쓰고 대상 이름에 "운영자"를 붙인다.
- ADR 0037: 권한 목록을 공통 코드와 따로 두는 이유, API 연결을 DB가 아니라 코드에 두는 이유, 요청마다 읽는 이유, 사장님은 DB로 관리하지 않는 이유(가게당 계정 하나, 모두 같은 메뉴).

테스트: 권한 없는 메뉴 API 403, 권한을 뺀 직후 같은 토큰으로 403, 숨긴 메뉴는 마스터도 403, 마스터 전용 메뉴를 다른 권한에 주는 요청 거절, 마스터 수정·삭제 거절, 자기 계정 변경 거절, 두 마스터가 동시에 서로 내리기, 쓰는 권한 삭제 거절, 사장님·운영자 API 교차 접근, 표시 누락 검사, 레벨별로 보이는 운영자(목록·개수·작업 기록·로그인 이력), 위 레벨과 같은 레벨 다른 권한의 상세 404, 자기 레벨 이상으로 올리기 거절, 없는 메뉴 주기 거절, 2차 인증을 켰을 때 일반 운영자도 코드 요구.

### 프론트

- `/admin/staff?tab=staff|roles|menus`. 탭은 메일 관리와 같은 공용 컴포넌트. 운영자 상세는 `Dialog`(모바일은 아래에서 올라오는 창).
- 왼쪽 메뉴는 `GET /api/admin/me/menus`로 그린다. `adminMenu.ts`에는 메뉴 코드별 주소·아이콘만 남긴다. 메뉴·권한을 저장하면 다시 불러온다. 화면 제목도 DB의 이름을 쓴다.
- `/admin`과 로그인 뒤 이동은 **쓸 수 있는 첫 메뉴**로 간다. 없으면 `AdminNoPermission`.
- 권한이 없는 주소로 들어오거나 `MENU_FORBIDDEN`을 받으면 `AdminNoPermission`을 보여 준다. 왼쪽 아래에는 "운영자 계정" 대신 권한 이름을 쓴다.
- 상세 창은 상태마다 왼쪽 아래 버튼이 다르다: 이용 중 `계정 정지`, 초대함 `설정 링크 다시 보내기`, 정지 `정지 해제`. 바꿀 수 없는 운영자(나, 같은 권한)는 권한 선택과 버튼 없이 `닫기`만 둔다.

---

## 이번에 하지 않는 것

손님 옵션 선택·장바구니, 손님 공지, 사장님 2차 인증, 문자·메일 인증, 공지 조회 수, 작업 기록 내려받기, 운영자 가게 상세의 옵션 표시, 사장님 직원 계정, 메뉴별 보기·수정 구분, 마스터가 다른 운영자의 인증 앱 연결을 초기화하는 기능.
