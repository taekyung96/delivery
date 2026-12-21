# 사장님 메뉴 관리 계획 — 메뉴 추가·수정·사진·품절·삭제

**대상:** 사장님 `/owner/menu`(모바일은 `/owner/menu/new`, `/owner/menu/{menuId}` 수정 화면). 기획서 §9 2단계 — 손님 주문 전에 메뉴가 있어야 한다.
**기준 ADR:** 0005, 0008(첨부파일), 0019(명명 규칙). 가게 관리 계획서(`2026-12-21-owner-store.md`)의 파일·검증 패턴을 그대로 쓴다.
**확인한 시안 파일:** `OwnerMenu.dc.html`(태블릿 1024 — 왼쪽 목록 + 오른쪽 수정 패널), `OwnerMobileMenu.dc.html`(모바일 목록 — 행마다 품절 스위치, 위쪽 바 +), `OwnerMobileMenuEdit.dc.html`·`OwnerMobileMenuDelete.dc.html`(2026-12-21 추가한 모바일 수정·삭제 확인), 캔버스 메모 `oMenuRule`. 손님 `StoreDetail.dc.html`(설명이 이름 아래 한 줄로 보임).

## 0. 시안 요약

| 기기      | 내용                                                                                                                                                                                                                                              |
| --------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 태블릿·PC | 제목 "메뉴 관리" + "메뉴 추가" 버튼. 왼쪽 목록(사진 56px·이름·가격·판매 중/품절 글자, 선택된 행은 파란 테두리), 오른쪽 패널 "메뉴 수정"/"메뉴 추가": 사진 96px + 사진 바꾸기, 메뉴 이름, 설명, 가격(원), 품절 처리 스위치, 삭제(빨간 글자) + 저장 |
| 모바일    | 목록: 안내 "메뉴를 누르면 수정 화면이 열려요. 품절은 스위치로 바로 바꿔요", 행마다 품절 스위치, 위쪽 바 + 버튼. 수정 화면: 위쪽 바 ← · "메뉴 수정" · 삭제, 같은 입력, 아래 고정 저장. 삭제는 바텀시트 확인                                        |

## 1. 설계 판단

| #   | 질문             | 결정                                                                                                                                                                              | 이유                                                        |
| --- | ---------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------- |
| D1  | 설명             | V8에서 `tb_menu.menu_description varchar(100) NULL` 추가. 선택 입력, 100자 이하                                                                                                   | 손님 가게 상세 시안에 설명이 있다. V1 스키마에 빠져 있었다  |
| D2  | 정렬             | 등록순(`menu_id` 오름차순). 순서 바꾸기 기능은 두지 않는다                                                                                                                        | 시안에 순서 조작이 없다                                     |
| D3  | 품절             | 목록 스위치·수정 화면 스위치 모두 즉시 반영(`PATCH .../sold-out`). 저장 버튼과 무관                                                                                               | 메모 `oMenuRule`. 가게 영업 스위치와 같은 방식              |
| D4  | 사진             | 가게 사진과 같은 `FileService.replaceImage`, 용도 `menu`. 새 메뉴는 **먼저 저장한 뒤** 사진을 올릴 수 있다(저장 전엔 사진 버튼 비활성 + 안내)                                     | 사진이 메뉴 ID에 붙는다. 가게 D1과 같은 패턴                |
| D5  | 삭제             | `use_yn = 'N'`(숨김). 확인 대화상자를 거친다(태블릿·PC 가운데, 모바일 바텀시트 — 공용 `Dialog`)                                                                                   | 주문 내역이 메뉴를 참조한다(db.md)                          |
| D6  | 권한             | 메뉴는 로그인한 사장님 가게의 것만. 남의 메뉴 ID면 `MENU_NOT_FOUND`(404) — 존재 여부를 드러내지 않는다. 가게가 없으면 `STORE_NOT_FOUND`                                           | 경로에 menuId가 있으므로 소유 확인 필수                     |
| D7  | 검증             | 이름 1~50자(공백 제거), 설명 0~100자(공백 제거, 비면 NULL), 가격 0 ~ 1,000,000원 정수                                                                                             | 가게 금액 상한과 같은 기준                                  |
| D8  | 모바일 수정 화면 | 별도 경로 `/owner/menu/new`, `/owner/menu/{menuId}`. 태블릿·PC는 `/owner/menu`의 오른쪽 패널(선택 상태는 화면 상태). 입력 폼은 공용 컴포넌트 `MenuEditForm` 하나를 두 곳에서 쓴다 | 모바일 시안이 별도 화면(뒤로가기)이다. 폼을 복사하지 않는다 |
| D9  | 모바일 위쪽 바   | `OwnerLayout`도 `MobileTopBarProvider`로 감싸고 `useMobileTopBar`로 목록의 + 버튼, 수정 화면의 ←·제목·삭제를 넣는다. JSX는 `useMemo`로 고정(무한 갱신 방지)                       | 운영자에서 만든 장치 재사용                                 |
| D10 | 빈 상태          | 가게 없음: "가게 정보를 먼저 저장해 주세요" + 가게 관리로 가는 링크. 메뉴 없음: "아직 메뉴가 없어요" + 메뉴 추가                                                                  | 첫 사용 흐름                                                |

## 2. DB — V8

```sql
ALTER TABLE tb_menu ADD COLUMN menu_description varchar(100);
COMMENT ON COLUMN tb_menu.menu_description IS '메뉴 설명 (선택, 100자 이하) — 손님 가게 상세에서 이름 아래 한 줄로 보인다';
```

## 3. API

| 메서드·경로                                | 요청                                       | 응답 `data`                      |
| ------------------------------------------ | ------------------------------------------ | -------------------------------- |
| `GET /api/owner/menus`                     | —                                          | `[MenuItem]` (삭제 제외, 등록순) |
| `POST /api/owner/menus`                    | `{ menuName, menuDescription, menuPrice }` | `MenuItem`                       |
| `PUT /api/owner/menus/{menuId}`            | 위와 같음                                  | `MenuItem`                       |
| `PATCH /api/owner/menus/{menuId}/sold-out` | `{ soldOut }`                              | `MenuItem`                       |
| `PUT /api/owner/menus/{menuId}/image`      | multipart `file`                           | `MenuItem`                       |
| `DELETE /api/owner/menus/{menuId}`         | —                                          | `null`                           |

- `MenuItem` = `{ menuId, menuName, menuDescription, menuPrice, soldOut, imageUrl }`. 모두 `OWNER` 권한(`/api/owner/**`).
- 새 오류 코드 `MENU_NOT_FOUND`(404, "메뉴를 찾을 수 없어요").

## 4. 구조

- 백엔드 `menu/` 도메인: `MenuOwnerApiController`, `MenuService(Impl)`, `MenuEntity`(설명 필드 추가), `MenuRepository`, Vo. 가게 조회는 `StoreService`의 기존 메서드로(사장님 → 가게).
- 프론트: `types/menu.ts`, `lib/api/menu.ts`, `app/owner/(main)/menu/page.tsx` + `_components/`(MenuList, MenuEditForm), `app/owner/(main)/menu/new/page.tsx`, `app/owner/(main)/menu/[menuId]/page.tsx`. 공용 `Switch`·`AmountField`·`PictureFrame`·`Dialog`·`TextField` 재사용, 설명은 `TextAreaField`(TextField와 같은 모양 공유 — `FIELD_CLASS`)를 새로 만든다.
- 768px 이상에서 `/owner/menu/{id}`로 직접 들어오면 `/owner/menu`로 보내 패널로 연다(선택 ID는 쿼리 `?menuId=`).

## 5. 테스트

- 통합: 가게 없음 → 목록·추가 `STORE_NOT_FOUND`, 추가·수정·품절·삭제 후 목록 제외, 남의 메뉴 수정·삭제·사진 404, 검증 범위, 사진 업로드 후 이전 사진 404, 손님·운영자 403
- 수동: 시안 대조(390·1024·1280), 실제 서버에서 샘플 사장님으로 추가·사진·품절·삭제

## 6. 작업 순서 (브랜치 `feat/owner-menu`)

| Task | 담당   | 내용                                                                                         |
| ---- | ------ | -------------------------------------------------------------------------------------------- |
| 1    | Sonnet | V8 + 메뉴 API + 통합 테스트                                                                  |
| 2    | Sonnet | 프론트 메뉴 관리(태블릿 패널·모바일 화면)                                                    |
| 3    | Opus   | 시안 대조·실제 서버 확인·문서(`docs/api/store.md`에 메뉴 추가, `schema.md`, `screens.md`)·PR |
