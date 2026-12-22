# 메뉴 카테고리 · 순서 바꾸기 — 구현 지시서

사용자가 2026-12-22에 시안을 승인하고 구현을 요청했다. 브랜치: `feat/menu-category`.
시안: `.playwright-mcp/mock-menucat/*.html`(같은 이름의 `.png`가 캡처). 고치지 않는다. 로고·"영업 중"이 검게 보이는 것은 캡처용 사본의 색 치환 문제라 무시한다.

| 시안 | 화면 |
| ---- | ---- |
| `OwnerMenuCategories` · `OwnerMobileMenuCategories` | 카테고리별 목록 (`/owner/menu`) |
| `OwnerMenuDrag` · `OwnerMobileMenuDrag` | 끌어서 옮기는 중 |
| `OwnerMenuCategoryManage` · `OwnerMobileMenuCategoryManage` | 카테고리 관리 창 |
| `OwnerMenuCategoryDelete` · `OwnerMobileMenuCategoryDelete` | 카테고리 삭제 확인 |
| `OwnerMenuOrderFailed` | 순서 저장 실패 토스트 (모바일도 같은 토스트) |
| `OwnerMobileMenuEditCategory` | 메뉴 수정의 카테고리 선택 |

먼저 읽을 것: `CLAUDE.md`, `.claude/rules/backend.md`, `db.md`, `frontend.md`, `docs/api/store.md` 4장, 기존 `menu` 도메인과 `frontend/app/owner/(main)/menu/_components/`.

## 정해진 규칙

| # | 규칙 |
| - | ---- |
| R1 | 카테고리는 사장님이 가게별로 만든다. 공통 코드(`tb_code`)를 쓰지 않는다 |
| R2 | 메뉴 하나에 카테고리 0~1개. 없으면 "분류 없음"으로 맨 아래 |
| R3 | 이름 앞뒤 공백 제거 후 1~20자, 같은 가게 안에서 중복 불가. 가게당 최대 20개 |
| R4 | 카테고리를 지우면 메뉴는 남고 "분류 없음"의 맨 뒤로, 원래 순서를 지켜 옮긴다. 카테고리는 이력이 필요 없어 행을 실제로 지운다 |
| R5 | 새 메뉴와, 수정 화면에서 카테고리를 바꾼 메뉴는 그 카테고리 맨 뒤로 간다. 카테고리가 그대로면 순서도 그대로다 |
| R6 | 메뉴 순서는 목록에서, 카테고리 순서는 "카테고리 관리" 창에서만 바꾼다 |
| R7 | 카테고리가 하나도 없으면 제목 없이 메뉴만 보인다(끌어서 순서는 바꿀 수 있다) |
| R8 | "분류 없음" 묶음은 카테고리가 있고 분류 없는 메뉴가 있을 때만 보인다 |
| R9 | 메뉴가 없는 카테고리도 제목은 보이고, 점선 상자에 "아직 메뉴가 없어요". 여기에도 메뉴를 놓을 수 있다 |

## DB — `V16__menu_category.sql` (파일 하나)

- `tb_menu_category`: `menu_category_id` bigserial PK, `store_id` FK, `menu_category_name` varchar(20), `sort_order` integer NOT NULL DEFAULT 0, `created_at`, `updated_at`. UK `(store_id, menu_category_name)`.
- `tb_menu`에 추가: `menu_category_id` bigint NULL FK, `sort_order` integer NOT NULL DEFAULT 0. FK 컬럼 인덱스도 둔다.
- 기존 메뉴는 모두 `sort_order = 0`이고, 정렬이 `sort_order, menu_id`라 지금 순서가 유지된다. 값을 채우는 UPDATE는 하지 않는다.
- `COMMENT ON` 필수, 이름은 `db.md` 규칙. V1~V15는 고치지 않는다. **통합 테스트를 처음 돌리는 순간 로컬 DB에 적용되므로 그 전에 내용을 확정한다.** `SchemaMigrationTest`를 맞춘다.

## 백엔드 (`menu` 도메인 안)

정렬: 카테고리 `sort_order, menu_category_id` → 분류 없음은 맨 뒤 → 메뉴 `sort_order, menu_id`. `findMyMenus`, `findMenusByStore` 둘 다 이 순서로 준다.

| API | 요청 | 응답 |
| --- | ---- | ---- |
| `GET /api/owner/menu-categories` | — | `[{ menuCategoryId, menuCategoryName }]` 순서대로 |
| `POST /api/owner/menu-categories` | `{ menuCategoryName }`, `@Idempotent` | 만든 항목 (맨 뒤에 추가) |
| `PUT /api/owner/menu-categories/{id}` | `{ menuCategoryName }` | 바뀐 항목 |
| `DELETE /api/owner/menu-categories/{id}` | — | `null` |
| `PUT /api/owner/menu-categories/order` | `{ menuCategoryIds: [..] }` 전체 | 순서대로의 목록 |
| `PUT /api/owner/menus/order` | `{ groups: [{ menuCategoryId: 숫자 또는 null, menuIds: [..] }] }` 전체 | 메뉴 목록 전체 |

- `MenuItem`에 `menuCategoryId`(없으면 null), `MenuSaveRequestVo`에 `menuCategoryId`(선택)를 추가한다. 기존 생성자 호출(테스트 포함)을 모두 맞춘다.
- 순서 저장은 **전체 배치**를 받는다. 보낸 id 집합이 지금 가게의 메뉴(카테고리) 집합과 정확히 같지 않으면(누락·추가·중복·남의 것) 아무것도 바꾸지 않고 409 `MENU_LIST_CHANGED`("메뉴가 바뀌었어요. 다시 불러올게요"). 같은 카테고리가 두 번 나와도 거절. 메뉴가 빈 카테고리는 groups에서 빠져도 된다.
- 남의·없는 카테고리: 404 `MENU_CATEGORY_NOT_FOUND`. 이름 중복: 409 `MENU_CATEGORY_DUPLICATED`("같은 이름의 카테고리가 있어요"). 동시에 추가해 UK에 걸린 경우도 같은 코드로 응답한다(500이 되지 않게).
- 동시성: 순서 저장·카테고리 삭제·메뉴 저장이 겹쳐도 FK 오류(500)가 나지 않게, 카테고리를 참조하거나 지우는 트랜잭션은 그 카테고리 행을 id 순서로 잠근 뒤(`PESSIMISTIC_WRITE`) 확인한다. 이미 지워졌으면 위의 404/409.
- 쓰기는 JPA, `@Transactional`은 ServiceImpl에만. 카테고리는 `MenuCategoryService`로 나누되 가게 확인 등 중복 코드를 만들지 않는다.
- 이동·재정렬에서 삭제된 메뉴(`use_yn='N'`)는 순서 대상이 아니다. 단 카테고리 삭제 때는 FK 때문에 삭제된 메뉴의 `menu_category_id`도 비운다.

통합 테스트: 위 API의 정상 흐름, R3~R5, 순서 저장의 집합 불일치·중복·남의 메뉴, 남의 카테고리로 메뉴 저장 404, 삭제된 메뉴가 있는 카테고리 삭제, 손님·운영자 403.

## 프론트

- 설치: `@dnd-kit/core@6.3.1`, `@dnd-kit/sortable@10.0.0`(필요하면 `@dnd-kit/utilities@3.2.2`). `@dnd-kit/react`(0.x)는 쓰지 않는다. 쓰기 전에 설치된 패키지의 타입 정의를 읽는다(웹 문서는 새 버전 위주다).
- 목록: 끄는 동안 다른 행은 **제자리에 둔다**(정렬 전략이 자리를 옮기지 않게 한다). 원래 자리는 점선 상자, 놓을 자리는 파란 가로선, 끄는 카드는 `DragOverlay`(그림자, 살짝 기울임 — 움직임 줄이기 설정이면 기울이지 않음).
- 손잡이만 끌기를 시작한다. 손잡이에 `touch-none`을 주고 나머지는 평소처럼 스크롤된다. 누르는 영역은 폭 32px 이상·높이 44px. `aria-label="{메뉴} 순서 바꾸기"`.
- 키보드: 손잡이에서 Space로 잡기, 위·아래로 이동(카테고리 경계도 넘는다), Space로 놓기, Esc 취소. 스크린리더 안내(`announcements`, `screenReaderInstructions`)는 한국어로.
- 놓으면 바로 화면에 반영하고 저장한다. 연달아 옮기면 저장을 **차례로** 보내고 마지막 배치가 남게 한다. 실패하면 마지막으로 저장된 배치로 되돌리고 토스트 "순서를 저장하지 못했어요 · 다시 시도"(다시 시도는 그 배치를 다시 보낸다). `MENU_LIST_CHANGED`면 메뉴·카테고리를 다시 불러오고 서버 문구를 토스트로 보인다. 제자리에 놓으면 요청하지 않는다.
- 배치를 계산하는 부분은 화면과 떼어 순수 함수로 둔다(`lib/utils/menuOrder.ts`).
- 카테고리 관리: `Dialog` 공용 컴포넌트를 쓴다(모바일은 기존 대화상자처럼 바텀시트). 추가·이름 바꾸기·삭제·순서. 추가·저장·삭제 중에는 기존 `useAsyncAction`으로 중복 클릭을 막는다. 이름은 한 번에 하나만 고칠 수 있다. 삭제 확인은 `ConfirmDialog`를 쓰고, 끝나면 관리 창으로 돌아온다. 오류 문구는 입력칸 아래.
- 카테고리 순서를 끌 때도 메뉴와 같은 손잡이·끌기 부품을 쓴다(중복 금지).
- 메뉴 추가·수정 폼 맨 위(사진 아래)에 카테고리 선택(`분류 없음` 포함). 카테고리가 없으면 `분류 없음`만 보인다. 저장 안 한 변경 확인(`useUnsavedGuard`)에 포함한다. 폼을 연 채로 목록에서 그 메뉴를 다른 카테고리로 끌면, 사용자가 선택칸을 건드리지 않은 경우 선택칸도 따라 바뀐다(다른 입력값은 유지).
- 선택칸은 이미 있는 `select` 모양(`PeriodSelect` 등)을 찾아 맞추고, 두 번째 사용처면 공용으로 옮긴다.
- 태블릿·PC 머리 줄 "카테고리 관리"(테두리 버튼) + "메뉴 추가". 모바일은 안내 문구 오른쪽에 "카테고리 관리".
- 디자인 토큰만 쓰고 임의값(`mt-[13px]`)은 쓰지 않는다. 날짜·문구 규칙은 기존과 같다.

## 문서

- `docs/adr/0027-menu-category-order.md`: 사장님별 카테고리(공통 코드 아님), 메뉴당 1개, 전체 배치 저장, dnd-kit 안정판 선택 이유.
- `docs/api/store.md`, `docs/db/schema.md`, `docs/design/screens.md` 갱신.

## 지킬 것

- **8080(백엔드)·3000(프론트 개발 서버)은 사용자가 테스트 중이다. 끄거나 다시 켜지 않는다.** 화면 확인은 별도로 빌드해 3100 포트에서 하고, 끝나면 자기가 켠 것만 끈다.
- `.env*` 파일은 읽지도 쓰지도 않는다. 우회도 하지 않는다. `./gradlew clean`, 강제 push, `rm -rf` 금지.
- DB는 통합 테스트로만 쓴다. 사용자의 가게·메뉴 데이터를 직접 바꾸지 않는다.
- 커밋·push를 하지 않는다. `.mcp.json`은 건드리지 않는다. 테스트에서 실제 메일을 보내지 않는다.
- 캡처와 확인 스크립트는 `.playwright-mcp/`에만 둔다.
- 결정이 필요한데 여기 없으면 가장 단순한 쪽으로 하고 보고에 적는다.

## 끝내기 전 확인

1. `./gradlew build`, `./gradlew integrationTest`
2. `npx tsc --noEmit`, `npm run lint`, `npm run build`
3. Playwright(가짜 API) 1024·390: 시안과 나란히 비교, 가로 넘침·콘솔 오류 없음. 마우스로 같은 카테고리·다른 카테고리·빈 카테고리로 옮기기, 키보드로 옮기기·취소, 저장 실패 되돌리기·다시 시도, 연달아 두 번 옮기기. 모바일은 터치로 손잡이 끌기와 손잡이 밖 스크롤.
4. 보고(한국어): 바뀐 파일, 실행한 명령과 결과, 시안과 다른 점, 시안 없이 만든 것, 확인하지 못한 것.
