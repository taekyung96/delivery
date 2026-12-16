# 사장님 화면 공용 레이아웃(사이드바) 계획

**확인한 시안 파일:** `OwnerOrders.dc.html`, `OwnerStore.dc.html`, `OwnerMenu.dc.html` (세 장의 `<nav>`와 `<main>` 머리 줄이 같은 구조), 디자인 시스템 README "레이아웃"(사장님 화면은 왼쪽 메뉴 200px + 본문)

**배경:** PR #4에서 로그인 후 화면에 위쪽 가로 바(`AccountBar`)를 만들었는데, 시안의 사장님 화면은 **왼쪽 사이드바 + 오른쪽 본문** 구조다. 시안대로 바꾼다. 운영자 화면은 시안이 없으므로(5단계) 위쪽 바를 그대로 둔다.

## 1. 시안 수치 → 구현 (1024×768 태블릿 기준)

### 전체

| 요소     | 시안                                                                                                      | 구현                                                                                      |
| -------- | --------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------- |
| 화면     | `display:flex`, 흰 바탕                                                                                   | `flex flex-1` (가로), 최소 높이는 화면 전체(`min-h-screen`)                               |
| 사이드바 | 폭 200px, 안쪽 20px(위아래)·12px(좌우), 오른쪽 1px `border-default`, 바탕 `bg-subtle`, 세로 flex, gap 4px | `w-50 shrink-0 px-3 py-5 border-r border-border-default bg-bg-subtle flex flex-col gap-1` |
| 본문     | 나머지 폭, 세로 flex                                                                                      | `flex-1 min-w-0 flex flex-col`                                                            |

### 사이드바 머리

| 요소        | 시안                                              | 구현                                                                                         |
| ----------- | ------------------------------------------------- | -------------------------------------------------------------------------------------------- |
| 묶음        | 안쪽 4px(위)·14px(좌우)·20px(아래), gap 2px       | `px-3 pt-1 pb-5 flex flex-col gap-1` (14px·2px는 간격 단계에 없어 12px·4px로)                |
| 서비스 이름 | 17/24 굵게 `primary`                              | `<Logo size="small" />` (로고 결정에 따름)                                                   |
| 부제        | "사장님 · 바삭치킨 역삼점", 13/20 `text-tertiary` | "사장님 · {닉네임}", `text-caption text-text-tertiary`. 가게 이름은 가게 API가 생기면 바꾼다 |

### 메뉴 항목 (`<nav aria-label="사장님 메뉴">`)

| 요소      | 시안                                                                   | 구현                                                                                  |
| --------- | ---------------------------------------------------------------------- | ------------------------------------------------------------------------------------- |
| 항목      | 최소 높이 48px, 좌우 14px, 모서리 12px, 아이콘–글자 10px, 15px 글자    | `min-h-12 px-3 rounded-md flex items-center gap-2 text-body-sm` (14px→12px, 10px→8px) |
| 보통      | 글자 `text-secondary`, 굵기 500                                        | `text-text-secondary font-medium`                                                     |
| 현재 화면 | 바탕 `primary-subtle`, 글자 `primary`, 굵기 700, `aria-current="page"` | `bg-primary-subtle text-primary font-bold` + `aria-current`                           |
| 아이콘    | 20px 선 아이콘, 선 2px, 끝 둥글게, 글자색 따름                         | 시안의 SVG 경로 그대로 (`size-5`, `stroke="currentColor"`)                            |
| 목록      | 주문 접수 `/owner`, 가게 관리 `/owner/store`, 메뉴 관리 `/owner/menu`  | `lib/constants/ownerMenu.ts` 한 곳에서 관리                                           |

시안 아이콘 경로:

- 주문 접수(영수증): `M6 3h12v18l-3-2-3 2-3-2-3 2z`, `M9 8h6M9 12h6`
- 가게 관리(가게): `M4 10l1.5-5h13L20 10`, `M5 10v10h14V10`, `M4 10h16`
- 메뉴 관리(목록): `M4 6h16M4 12h16M4 18h10`

### 사이드바 아래쪽

| 요소           | 시안                 | 구현                                                                                                                             |
| -------------- | -------------------- | -------------------------------------------------------------------------------------------------------------------------------- |
| 빈 공간        | `flex-grow:1`        | `flex-1`                                                                                                                         |
| 영업 상태 카드 | "● 영업 중" + "변경" | **이번에 만들지 않음.** 가게 API(영업 켜기·끄기)를 만들 때 추가                                                                  |
| 로그아웃       | **시안에 없음**      | 사이드바 맨 아래 텍스트 버튼 "로그아웃" (`min-h-11 px-3 text-label text-text-secondary`, 왼쪽 정렬). 시안 다음 개정 때 반영 요청 |

### 본문 머리 줄 (각 페이지 공통)

| 요소   | 시안                                       | 구현                                                                                     |
| ------ | ------------------------------------------ | ---------------------------------------------------------------------------------------- |
| 줄     | 높이 72px, 좌우 24px, 양 끝 정렬, gap 16px | `OwnerPageHeader` 컴포넌트: `h-18 shrink-0 px-6 flex items-center justify-between gap-4` |
| 제목   | 22/30 굵게                                 | `text-title-3 font-bold`                                                                 |
| 오른쪽 | 화면별 안내 문구 또는 버튼(저장·메뉴 추가) | `actions` 자리(선택)                                                                     |
| 내용   | 좌우 24px, 아래 24px                       | 각 페이지가 `px-6 pb-6`로 채움                                                           |

## 2. 구조 변경

- **접근 제한을 훅으로 분리:** `hooks/useRoleGuard.ts`(허용 역할, 로그인 경로) → `{ member }`. 비로그인·다른 역할이면 `window.location.replace(로그인 경로)`. 지금 `RoleGuardLayout` 안의 로직을 옮긴다(접근 제한은 이 훅 한 곳).
- **역할별 화면 틀:**
    - `components/layout/OwnerLayout.tsx` (client): `useRoleGuard("OWNER")` + 사이드바 + 본문.
    - `components/layout/AdminLayout.tsx` (client): `useRoleGuard("ADMIN")` + 기존 `AccountBar` + 본문.
    - `RoleGuardLayout`은 삭제한다.
- **로그아웃 공통화:** `AccountBar`와 사이드바가 같은 로그아웃 동작을 쓰므로 `components/layout/LogoutButton.tsx`(로그아웃 → 하드 이동, 처리 중 잠금)로 뺀다. 모양은 `variant`로 버튼형(운영자 상단 바)·텍스트형(사장님 사이드바).
- **페이지:**
    - `/owner`(주문 접수) 자리 표시 화면을 `OwnerPageHeader title="주문 접수"` + 안내 문구로 바꾼다.
    - `/owner/store`, `/owner/menu` 자리 표시 페이지를 새로 만든다("준비 중", 메뉴 404 방지).
    - 모든 `(main)` 페이지에 `export const instant = false`.
- **반응형:** 사장님 주 기기는 태블릿(768px 이상)이다. 768px 미만에서는 사이드바를 위쪽 가로 메뉴로 바꾼다(`flex-col md:flex-row`, 메뉴는 가로 스크롤). 시안에 없는 크기라 최소한으로만 처리한다.

## 3. 확인

- `npm run build && npm run lint`
- 브라우저 1024×768: 시안 `OwnerOrders`와 나란히 비교(사이드바 폭·색·현재 메뉴 강조·머리 줄 높이), 메뉴 이동 시 현재 메뉴 표시 변경, 로그아웃 → 로그인 화면, 운영자 화면은 위쪽 바 그대로
