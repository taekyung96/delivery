# 운영자 1차 계획 — 사장님 관리 (목록·등록·상세·정지·링크 재발송)

**대상:** 운영자 `/admin`(→ `/admin/owners`), `/admin/owners/{userId}`. 기획서 §9 5단계 운영자 화면 중, 테스트에 꼭 필요한 사장님 계정 관리를 먼저 만든다. 지금까지 사장님 등록은 curl로만 할 수 있었다.
**기준 ADR:** 0004(운영자 역할), 0010(이메일 암호화·해시), 0016(로그인), 0020(로그인 보안·설정 링크)
**확인한 시안 파일 (사용자 승인 2026-12-21):**

- 모바일 390: `AdminMobileOwners`, `AdminMobileDrawer`, `AdminMobileOwnerRegister`, `AdminMobileOwnerDetail`, `AdminMobileOwnerSuspend`
- 태블릿 1024: `AdminTabletOwners`, `AdminTabletOwnerDetail`
- PC 1280: `AdminOwners`, `AdminOwnerRegister`, `AdminOwnerRegistered`, `AdminOwnerMailFailed`, `AdminOwnerDetail`, `AdminOwnerSuspend`, `AdminOwnerSuspended`
- 캔버스 운영자 규칙 메모(`aRule`)

## 0. 시안 요약

| 화면      | 내용                                                                                                                                                                                                                                          |
| --------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 레이아웃  | 사장님과 같다 — 태블릿 사이드바 200px·메뉴 15px, PC 1024~1279px 240px·1280px~ 280px·메뉴 16px, 모바일 위쪽 바 ≡ + 서랍 280px. 로고 아래 "운영자", 사이드바 아래 "운영자 · 로그아웃"                                                           |
| 메뉴      | 사장님 관리(이번), 가게 조회·주문 조회·메일 발송 이력·로그인 이력(2차 — **메뉴에 넣지 않는다**, 빈 링크를 두지 않음)                                                                                                                          |
| 목록      | 상태 필터(전체·사용 중·비밀번호 설정 전·정지 + 건수), 이름·이메일 검색, 태블릿·PC 표(이름·이메일·가게·상태·마지막 로그인·등록일, 태블릿은 등록일 생략), 모바일 카드. 이메일은 가림(`m****@naver.com`). 20명씩                                 |
| 등록      | 태블릿·PC 가운데 대화상자, 모바일 바텀시트. 이메일·이름 → "등록하고 메일 보내기" → 완료(메일 보냄 / 실패 + "링크 다시 보내기")                                                                                                                |
| 상세      | 이름 + 상태 배지, 계정 정보(전체 이메일·등록일·비밀번호 설정일·마지막 로그인), 가게(이름·분류·영업 상태·주문 조건, 없으면 "아직 가게를 등록하지 않았어요"), 계정 관리(설정 링크 다시 보내기·계정 정지 / 정지면 정지 해제만), 최근 로그인 기록 |
| 정지 확인 | 대화상자(모바일 바텀시트), "정지하기"(danger)                                                                                                                                                                                                 |

## 1. 설계 판단 (권장)

| #   | 질문              | 권장                                                                                                                                                                                                                                                                                                                    | 이유                                                                                            |
| --- | ----------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------- |
| D1  | 상태 판단         | `SUSPENDED`면 정지, 아니고 비밀번호가 NULL이면 비밀번호 설정 전(`PENDING`), 그 외 사용 중(`ACTIVE`). 서버가 `ownerStatus`로 계산해 준다                                                                                                                                                                                 | 화면마다 계산 규칙을 두지 않는다                                                                |
| D2  | 검색              | 이름은 부분 일치(`ILIKE`), 이메일은 **정확히 일치할 때만**(해시 비교)                                                                                                                                                                                                                                                   | 이메일은 암호화 저장이라 부분 검색이 불가능하다(ADR 0010). 입력에 `@`가 있으면 이메일로 본다    |
| D3  | 이메일 노출       | 목록은 서버에서 가려서(`앞 1글자 + **** + @도메인`) 내려주고, 원문은 상세 API에서만 준다                                                                                                                                                                                                                                | 개인정보 최소 노출. 가리는 규칙을 서버 한 곳에 둔다                                             |
| D4  | IP 노출           | 로그인 기록 IP는 IPv4 앞 2칸만(`211.36.*.*`), IPv6은 앞 4그룹만                                                                                                                                                                                                                                                         | 시안 규칙. 운영자도 전체 IP는 필요 없다                                                         |
| D5  | 목록 조회 방식    | MyBatis 매퍼 1개(`UserAdminMapper.xml`) — 사장님 + 가게(LEFT JOIN) + 필터·검색·페이지·상태별 건수                                                                                                                                                                                                                       | 조건이 바뀌는 목록 조회라 JPA+MyBatis 규칙(조회는 MyBatis)에 맞고, 프로젝트 첫 매퍼 사례가 된다 |
| D6  | 페이지            | `page`(0부터)·20개 고정, 최신 등록순. 응답 `{ items, page, totalPages, totalCount, counts: { all, active, pending, suspended } }`                                                                                                                                                                                       | 필터 칩 건수를 한 번에 그린다                                                                   |
| D7  | 공용 레이아웃     | 사장님 레이아웃 부품(`OwnerSidebarContent`·`OwnerMobileDrawer`·`OwnerMobileTopBar`·`OwnerPageHeader`·`OwnerPageBody`)을 **역할 공용**으로 바꾼다(메뉴 목록·부제·아래쪽 영역을 props로). 이름은 `AppSidebarContent`·`AppMobileDrawer`·`AppMobileTopBar`·`PageHeader`·`PageBody`. 사장님 쪽 사용처도 같은 커밋에서 바꾼다 | 공통화 규칙: 두 번째 사용처가 생겼다. 복사하지 않는다. `AccountBar`는 쓰는 곳이 없어지면 지운다 |
| D8  | 대화상자·바텀시트 | `components/common/Dialog`(디자인 시스템 컴포넌트) — 768px 이상 가운데 대화상자, 미만 바텀시트. 포커스 가두기·Esc 닫기·`aria-modal`                                                                                                                                                                                     | 등록·정지 확인 두 곳에서 쓴다. 이후 거절 사유 등에서도 쓴다                                     |
| D9  | 등록 결과         | 등록 API 응답 `mailSent`로 완료/실패 화면을 나눈다. 실패면 "링크 다시 보내기" = 재발송 API                                                                                                                                                                                                                              | 시안 A1-2·A1-3                                                                                  |
| D10 | 감사 기록         | 이번에도 없음 (인수인계 노트 "운영자 화면 작업 때" 항목 유지)                                                                                                                                                                                                                                                           | 범위 고정                                                                                       |

## 2. API (새로 만들 것 2개, 나머지는 있음)

| 메서드·경로                              | 응답 `data`                                                                                                                                                                                                                                                                       |
| ---------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `GET /api/admin/owners?status=&q=&page=` | `{ items: [{ userId, userName, maskedEmail, storeName, ownerStatus, lastLoginAt, createdAt }], page, totalPages, totalCount, counts: { all, active, pending, suspended } }` — `status`: `ACTIVE`·`PENDING`·`SUSPENDED`·없음(전체). `counts`는 검색어만 반영(상태 필터 무시)       |
| `GET /api/admin/owners/{userId}`         | `{ userId, userName, userEmail, ownerStatus, createdAt, passwordChangedAt, lastLoginAt, store: { storeName, categoryCode, open, minOrderAmount, deliveryFee } \| null, recentLogins: [{ loginAt, success, failureReason, maskedIp }] (최근 10건) }` — 사장님이 아니면 `NOT_FOUND` |
| 있음                                     | `POST /api/admin/owners`, `POST /api/admin/owners/{id}/password-setup-link`, `POST /api/admin/users/{id}/suspend`·`/activate`                                                                                                                                                     |

- 가리기 유틸: `global/util/MaskingUtils.maskEmail`·`maskIp` + 단위 테스트.
- `failureReason`은 코드 그대로 주고 화면에서 라벨로 바꾼다: `BAD_CREDENTIALS`·`LOCK_STARTED` → "비밀번호 틀림", `LOCKED` → "잠김 중 시도", `PASSWORD_CHANGE_MISMATCH` → "현재 비밀번호 틀림(변경)". (라벨 함수 `lib/utils/loginFailureLabel.ts`)

## 3. 프론트

| 위치                                                         | 내용                                                                                           |
| ------------------------------------------------------------ | ---------------------------------------------------------------------------------------------- |
| `lib/constants/adminMenu.ts`                                 | `ADMIN_MENU` — 사장님 관리 1개 (frontend.md: 관리자 메뉴는 이 파일 한 곳)                      |
| `components/layout/AdminLayout.tsx`                          | 공용 사이드바·서랍으로 다시 구성 (`useRoleGuard`·`usePasswordChangeGuard` 유지)                |
| `app/admin/(main)/page.tsx`                                  | `/admin/owners`로 이동(replace)                                                                |
| `app/admin/(main)/owners/page.tsx` + `_components/`          | 목록(필터 칩·검색·표/카드·페이지), 등록 대화상자, 등록 결과                                    |
| `app/admin/(main)/owners/[userId]/page.tsx` + `_components/` | 상세 카드 4개, 링크 재발송(결과를 `role="status"`로), 정지 확인 대화상자, 정지 해제            |
| `components/common/`                                         | `Dialog`, `Badge`(상태 배지 — 디자인 시스템 Badge, 색은 토큰), `Chip`(필터 칩, `role="radio"`) |
| `lib/api/adminOwner.ts`, `types/adminOwner.ts`               | API 함수·타입                                                                                  |

- 표는 `overflow-x: auto` 상자 안에. 검색은 입력 후 Enter 또는 300ms 디바운스 중 Enter만(단순하게).
- `(main)` 아래 모든 `page.tsx`에 `export const instant = false`.

## 4. 테스트

- 단위: `MaskingUtils`(이메일 짧은 앞부분·IPv4·IPv6·null)
- 통합: 목록 필터 3종·이름 검색·이메일 정확 검색·건수·페이지, 사장님 아닌 ID 상세 404, 상세에 가게 있음/없음, 로그인 기록 10건 제한·IP 가림, 손님·사장님 토큰으로 403

## 5. 작업 순서 (브랜치 `feat/admin-owners`, 가게 관리 PR 머지 후)

| Task | 담당   | 내용                                                                                                       |
| ---- | ------ | ---------------------------------------------------------------------------------------------------------- |
| 1    | Sonnet | 백엔드: 매퍼·목록·상세 API·가리기 유틸·테스트                                                              |
| 2    | Sonnet | 프론트: 공용 레이아웃 전환(사장님 포함)·AdminLayout·Dialog/Badge/Chip·목록·등록·상세                       |
| 3    | Opus   | 시안 대조(390·1024·1280, 운영자 + 사장님 레이아웃 회귀), 리뷰, 문서(`docs/api/admin.md`, `screens.md`), PR |
