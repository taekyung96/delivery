---
paths:
    - "frontend/**"
---

# 프론트엔드 규칙 (Next.js App Router · TypeScript · Tailwind)

## 네이밍

| 대상                | 규칙                                                 |
| ------------------- | ---------------------------------------------------- |
| React 컴포넌트 파일 | PascalCase (`OrderCard.tsx`)                         |
| React 훅 파일       | camelCase + `use` 접두사 (`useCart.ts`)              |
| TS 인터페이스·타입  | PascalCase, `I` 접두사 금지 (`Order`, `IOrder` 아님) |
| CSS·Tailwind 클래스 | kebab-case                                           |

## 구조

- 컴포넌트는 기본적으로 서버 컴포넌트(서버에서 렌더링되는 컴포넌트)로 만든다. 클릭·입력 같은 상호작용이 필요할 때만 `'use client'`를 붙인다.
- 화면 경로는 라우트 그룹(URL에 영향 없이 폴더로 화면 묶음을 나누는 기능)으로 역할별로 나눈다.
    ```
    app/
    ├── (customer)/        # 손님: /
    ├── owner/             # 사장님: /owner/**
    └── admin/             # 운영자: /admin/**
    ```
- 정적 파일 위치:
    - `app/`에는 Next.js가 이름으로 자동 처리하는 파일만 둔다. `icon.svg`(파비콘), `globals.css`(전역 스타일, 루트 `layout.tsx`가 import)
    - 이미지 등 그 밖의 정적 파일은 `public/` 아래 종류별 폴더에 둔다. 예: `public/images/delivery-logo-512.jpg` → 주소 `/images/delivery-logo-512.jpg`
    - 화면별 스타일은 Tailwind 클래스로 쓰고 CSS 파일을 따로 만들지 않는다.
- 백엔드 호출은 `lib/api/`의 공통 함수로만 한다. 컴포넌트에서 `fetch`를 직접 흩어 쓰지 않는다.
- `any`를 쓰지 않는다. API 응답 타입은 `types/`에 정의한다.

## 결제·금액

- 화면에서는 금액을 **표시만** 한다. 금액 계산 로직을 프론트에 두지 않는다.
- 날짜는 연도까지 보여 준다(`2026-12-22`, `2026-12-22 14:00` — `lib/utils/formatDateTime.ts`). 주문 접수 보드처럼 오늘 일만 다루는 곳은 `HH:mm`만 쓴다.
- 토스 **클라이언트 키**만 프론트에 둔다 (`NEXT_PUBLIC_` 환경 변수). 시크릿 키는 절대 프론트에 두지 않는다.

## 공통화

| 종류                            | 위치                 | 예                                                        |
| ------------------------------- | -------------------- | --------------------------------------------------------- |
| 공용 함수                       | `lib/utils/`         | `formatPrice()`, `formatDateTime()`, `orderStatusLabel()` |
| 공용 훅                         | `hooks/`             | `useCart()`, `useAuth()`                                  |
| 공용 UI 컴포넌트                | `components/common/` | `Button`, `PriceText`, `OrderStatusBadge`, `EmptyState`   |
| 역할 화면끼리 공유하는 레이아웃 | `components/layout/` | `OwnerLayout`, `AdminTable`                               |
| 백엔드 호출                     | `lib/api/`           | `fetchOrders()`, `confirmPayment()`                       |

- 같은 Tailwind 클래스 묶음(버튼·카드·뱃지 모양 등)이 2곳 이상 나오면 컴포넌트로 만든다. 클래스 문자열을 페이지마다 복사하지 않는다.
- 페이지 파일(`app/**/page.tsx`)에는 화면 조립만 두고, 재사용 가능한 로직·UI는 위 공용 위치로 뺀다.
- 한 화면에서만 쓰는 컴포넌트는 그 화면 폴더의 `_components/`에 두고, 다른 화면에서도 쓰게 되면 `components/common/`으로 옮긴다.

## 인증 (ADR 0006, 0016)

- 토큰은 HttpOnly 쿠키로만 다룬다. localStorage·sessionStorage·자바스크립트 변수에 토큰을 저장하지 않는다.
- `lib/api/`의 공통 함수(`apiFetch`, `client.ts`)가 브라우저 요청에 쿠키를 포함하고(`credentials: 'include'`), 401 응답이면 `/api/auth/refresh`로 한 번 재발급한 뒤 원래 요청을 다시 보낸다. 재발급도 실패하면 로그인 화면으로 보낸다. `client.ts`는 브라우저 전용이다(서버 컴포넌트에서 쓰지 않는다).
- `apiFetch`는 쓰기 요청에 `X-XSRF-TOKEN` 헤더를 붙인다. `XSRF-TOKEN` 쿠키가 없으면 `GET /api/auth/csrf`로 먼저 받는다.
- 401 재발급은 동시에 여러 요청이 실패해도 한 번만 보낸다. 서버는 이미 교체된 Refresh 토큰이 10초가 지나 다시 오면 탈취로 보고 그 회원의 토큰을 전부 폐기한다. 10초 안이면 401만 돌려주므로, 재발급이 실패해도 원래 요청을 한 번 더 보낸다(다른 탭이 갱신한 쿠키를 쓰기 위해).
- `apiFetch(path, init, { redirectOnUnauthorized })`: 재발급까지 실패했을 때 로그인 화면으로 보낼지 정한다. 기본값은 `true`이고, 로그인 여부만 확인하는 호출(`fetchMe` 등)은 `false`로 호출해 중복 이동을 막는다 — 이동은 `useRoleGuard`가 맡는다.
- 로그인 성공·로그아웃·역할 불일치로 인한 이동은 `router.replace`가 아니라 `window.location.replace`(새로 불러오기)를 쓴다. `cacheComponents`가 떠난 화면을 `<Activity mode="hidden">`으로 숨겨 상태를 유지하기 때문에, 하드 이동으로 로그인 폼 입력값·이전 계정 상태가 남지 않게 한다.
- 서버 컴포넌트에서 로그인 사용자 데이터를 가져올 때는 요청 쿠키를 Spring 호출에 그대로 전달한다. 이 처리도 `lib/api/` 안에 둔다.
- 간편 로그인 버튼은 Spring의 `/oauth2/authorization/{kakao|naver|google}`로 이동만 한다. 로그인 처리 로직을 프론트에 두지 않는다.
- 로그인 여부·역할에 따른 화면 접근 제한은 `useRoleGuard` 훅 한 곳에서 처리한다. 실제 권한 검사는 Spring이 하므로 화면 제한은 사용 편의용이다.
- 역할 화면은 `app/{owner|admin}/(main)/layout.tsx`에서 역할별 레이아웃(`OwnerLayout`·`AdminLayout`)으로 감싼다. 두 레이아웃 모두 안에서 `useRoleGuard`로 접근을 제한한다. 로그인 화면은 `(main)` 밖에 둔다.
- 사장님 화면은 768px 이상에서 왼쪽 고정 사이드바(200/240/280px), 그 아래에서는 위쪽 바 + ≡ 버튼으로 여는 서랍으로 보여준다. 두 모양 모두 `components/layout/AppSidebarContent.tsx`(로고·가게 표시, 메뉴, 로그아웃) 하나를 그대로 쓴다.
- `(main)` 아래의 **모든 `page.tsx`에 `export const instant = false`**를 넣는다. 로그인 확인 전에는 페이지를 그리지 않아 Next 16의 instant 검증이 경고를 내고, 레이아웃의 설정은 하위 페이지에 적용되지 않는다.

## 코드값 (ADR 0005)

- 상태값·코드값 목록과 라벨은 `GET /api/codes/{그룹}`에서 받는다. 공용 훅 `useCodes('ORDER_STATUS')`로만 가져온다.
- 페이지에 `"결제 완료"` 같은 라벨이나 `if (status === 'PAID')` 식의 라벨 분기를 직접 쓰지 않는다.
- 상태 표시는 공용 컴포넌트(`OrderStatusBadge`, `PaymentStatusBadge`)로만 한다. 상태별 색상은 이 컴포넌트 한 곳에서 정한다.
- 관리자 메뉴 목록은 `lib/constants/adminMenu.ts` 한 곳에서 관리한다.

## 디자인

- 기준: [배달 주문 디자인 시스템](https://claude.ai/artifact/WCFcuX5w6bCAmbkpgrGrBN). 색·글자·간격·모서리는 이 시스템의 토큰 이름으로만 쓰고, 컴포넌트 11개(Button, Chip, Badge, TextField, Switch, QuantityStepper, StatusSteps, EmptyState, InfoCard, Dialog, Navigation)는 `components/common/`에 같은 이름으로 만든다.
- 화면을 계획하거나 구현하기 전에 **시안에서 그 화면을 먼저 열어 보고** 배치·문구·크기·상태(오류·로딩)를 계획서에 옮긴다. 디자인 시스템 컴포넌트 규격만 보고 화면을 짜지 않는다.
    - **새 화면뿐 아니라 기존 화면·공용 레이아웃(헤더·사이드바·로그인 등)을 고칠 때도 같다.** "작은 수정"이라도 예외 없다.
    - 어느 시안을 볼지는 `docs/design/screens.md`의 "경로 ↔ 시안 파일" 표로 찾는다. 표에 없는 화면이면 표부터 채운다.
    - **시안이 없으면 시안부터 (2026-12-21 사용자 결정)**: 만들 화면·상태(로딩·빈 상태·오류·계정 영역 등)에 시안이 없으면 구현하지 않는다. 먼저 시안 캔버스에 시안을 그려 사용자에게 링크로 보여 주고, 승인받은 뒤 구현한다. 규칙 메모만 있는 기기(태블릿·PC 배치 규칙)는 예외.
    - **시안 캔버스 정리 규칙 (2026-12-22 사용자 결정)**: 시안을 추가하거나 옮길 때 아래를 지킨다. 날짜·작업 단위로 묶지 않는다.
        - 페이지는 `기기 · 역할`로 나눈다: 모바일(390) · 태블릿(768~1024) · PC(1280~) × 손님 · 사장님 · 운영자, 그리고 `공통`, `이전 시안 (쓰지 않음)`. 기기는 시안의 폭으로 정한다.
        - 페이지 안은 **메뉴별 구역**으로 나누고 순서는 실제 왼쪽 메뉴 순서를 따른다(로그인 → 왼쪽 메뉴·프로필 → 각 메뉴). 새 시안은 해당 메뉴 구역에 넣고, 없는 메뉴면 구역을 만든다.
        - 구역 안은 기본 화면 → 상태(빈 화면·오류·불러오는 중) → 대화상자·상세 순서다. 규칙 메모는 그 구역의 마지막 시안 오른쪽에 둔다.
        - 새 시안으로 바뀐 옛 시안은 지우지 않고 `이전 시안`으로 옮긴다.
        - 간격: 옆 시안 80px, 줄 사이 120px, 구역 제목은 시안 260px 위. 올리기 전에 겹치는 시안이 없는지 확인한다.
        - 파일 이름은 `역할(+Mobile·Tablet)+화면+상태`로 짓고(`OwnerMobileOrdersEmpty.dc.html`), 옮겨도 바꾸지 않는다. 새 시안은 `docs/design/screens.md` 표에도 적는다.
    - **역할 간 디자인 통일 (2026-12-21)**: 사장님·운영자·손님 화면에서 같은 역할을 하는 요소(머리 줄·뒤로가기·대화상자·바텀시트·배지·카드·로딩)는 한 가지 모양만 쓴다. 기준은 먼저 승인된 시안이고, 코드는 공용 컴포넌트(`PageHeader`·`Dialog`·`Badge`·`PageLoading` 등)로만 그린다. 새 역할 시안을 그릴 때 기존 시안의 같은 요소를 먼저 찾아 규격을 맞춘다.
    - **구현 후 대조 검토**: 화면을 만들거나 고치면 보고 전에 시안과 같은 폭(모바일 390, 시안이 있는 태블릿·PC 폭, 규칙만 있는 기기는 768·1280)으로 실제 화면을 캡처해 시안 캡처와 나란히(가능하면 픽셀 차이로) 비교하고, 다른 곳을 고친 뒤 보고한다. 비교 이미지는 `.playwright-mcp/`에만 둔다.
    - 시안이 없는 기기(태블릿·PC)는 시안 캔버스의 **규칙 메모**(`project/canvas.json`의 `notes`)와 `screens.md` 반응형 표를 따른다. 다른 역할 화면의 배치(예: 사장님 로그인 카드)를 빌려 쓰지 않는다.
    - 화면 작업 계획서와 PR 본문에 **확인한 시안 파일명**(예: `OwnerOrders.dc.html`)을 적는다. 시안이 없는 화면이면 "시안 없음"과 그때 따른 기준을 적는다.
- 간격은 Tailwind 기본 4px 단위(`mt-1`=4px)를 그대로 쓰고 1·2·3·4·5·6·8·10 단계만 쓴다. `mt-[13px]` 같은 임의값은 쓰지 않는다. 시안 값이 이 단계에 없으면 가장 가까운 단계로 맞추고 계획서에 적는다.
- **버튼 크기 (2026-12-21 사용자 결정)**: 공용 `Button`의 `size`는 `large`(56px)·`medium`(48px) 두 가지만 쓴다. 이름은 바꾸지 않는다. 터치 기준(애플 44pt·머티리얼 48dp)이라 가장 작은 버튼도 48px이다(부트스트랩 `btn-lg`와 같은 크기).
    - **대화상자·바텀시트·팝오버 안 버튼 = `medium`** (확인·취소·거절·수락 등).
    - **화면 맨 아래 꽉 차는 주 버튼 = `large`** (로그인, 메뉴 저장, 주문하기 등).
    - **사장님·운영자 PC 화면은 작게 (2026-12-25 사용자 결정)**: 마우스를 쓰는 768px 이상에서만 입력칸·`medium` 버튼 40px, 필터 칩 36px, 표 줄 48px로 줄인다. 레이아웃의 `data-compact` 안에서만 켜지는 `compact:` 변형(`globals.css`)으로 적는다. 터치 기기·손님 화면·로그인 화면·`large` 버튼은 그대로다. 높이를 직접 적는 새 버튼·입력칸에도 `compact:` 높이를 함께 적는다.
    - 표·목록 줄 안 버튼, 머리 줄 옆 버튼 = `medium`. 더 작은 크기가 필요해지면 시안부터 그리고 `Button`에 크기를 추가한다.
- 로고는 `components/common/Logo.tsx` 한 곳에서만 그린다. 서비스 이름은 `lib/constants/service.ts`의 `SERVICE_NAME`만 쓴다.
- 색·글꼴·간격은 디자인 토큰(디자인 기본값에 이름을 붙인 것, Tailwind 설정에 정의)만 쓴다. `#ff6600`, `13px` 같은 값을 직접 쓰지 않는다.
    - 글자색 토큰 이름이 `text-primary`·`text-secondary`라서 Tailwind 클래스는 **`text-text-primary`**(검정 글자)다. `text-primary`는 브랜드 파랑(`--color-primary`) 글자이므로 헷갈리지 않는다.
- 사장님 화면 본문은 `OwnerPageBody`로 감싼다(모바일 16px, 태블릿·PC 24px 여백). 페이지마다 여백 클래스를 복사하지 않는다.
- 화면별 주 사용 기기: 손님은 모바일, 사장님은 태블릿, 운영자는 PC. Flexbox·Grid로 반응형으로 만들되 이 기기를 기준으로 설계한다.
- 들여쓰기 4칸은 `.prettierrc`의 `"tabWidth": 4`로 강제한다.
