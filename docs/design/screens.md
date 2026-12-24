# 화면 목록 (1차)

디자인 시안 요청과 프론트 구현의 기준 목록이다. 각 화면은 "꼭 들어갈 상태"까지 시안에 포함한다.

- 시안: [배달 주문 화면 시안](https://claude.ai/artifact/FPcQkQHCoSp87DeNRdo5Zc) (비공개 링크)
- 디자인 시스템: [배달 주문 디자인 시스템](https://claude.ai/artifact/WCFcuX5w6bCAmbkpgrGrBN) (토큰·컴포넌트 기준, 비공개 링크)

## 경로 ↔ 시안 파일

화면을 만들거나 고치기 전에 아래 시안 파일을 연다(`.claude/rules/frontend.md` — 디자인). 시안 파일은 시안 아티팩트의 `project/` 아래에 있다.

시안 캔버스의 페이지는 **`기기 · 역할`**(모바일·태블릿·PC × 손님·사장님·운영자)로 나뉘고, 페이지 안은 메뉴별 구역이다. 공용 상태는 `공통`, 바뀐 옛 시안은 `이전 시안` 페이지에 있다. 시안이 없는 기기에는 "어떤 규칙으로 처리하는지" 메모가 붙어 있다. 정리 규칙은 `.claude/rules/frontend.md`의 "시안 캔버스 정리 규칙"을 따른다.

| 경로 / 공용 영역                                    | 시안 파일                                                                                                                            | 비고                                                                                                                                                                     |
| --------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| 왼쪽 메뉴 접기·구역 (사장님·운영자 공용) | `OwnerSidebarTone`(**A-1**)·`OwnerSidebarStyles`(A안)·`OwnerRailMenu`·`OwnerRailOrders`·`OwnerRailExpanded`·`OwnerRailStates`("가. 아이콘만")·`AdminRailOwners`·`AdminSideExpanded` (`.playwright-mcp/mock-rail/`) | 768px 이상. 접으면 폭 64px에 아이콘만, 펼친 폭은 200·240·280px 그대로. 처음에는 1024px 미만 접힘·이상 펼침, 누른 선택은 `localStorage`에 기억해 폭과 관계없이 따른다(사장님·운영자 같은 값). 구역은 로고 칸(72px)·내 가게 카드·메뉴 묶음·프로필. 바탕은 흰색, 현재 메뉴만 진한 파란색. 접기 버튼은 로고 칸 오른쪽, 접으면 로고 칸 아래. 휴대폰 서랍은 펼친 구역에 접기 버튼 없음 |
| `/owner/login`                                      | `OwnerLogin.dc.html` · 모바일 `OwnerMobileLogin.dc.html`                                                                             | 서비스 이름 자리는 `Logo` 컴포넌트                                                                                                                                       |
| `/owner/login` 잠금·정지 상태 (`/admin/login` 같음) | `OwnerLoginLocked`·`OwnerLoginSuspended.dc.html` · 모바일 `OwnerMobileLoginLocked`·`OwnerMobileLoginSuspended.dc.html`               | 잠금은 비밀번호 칸 비우고 버튼 비활성(회색). 정지는 비밀번호가 맞을 때만                                                                                                 |
| `/owner/password` (`/admin/password` 같음)          | `OwnerPasswordChange`·`OwnerPasswordChangeDone.dc.html` · 모바일 `OwnerMobilePasswordChange`·`OwnerMobilePasswordChangeDone.dc.html` | 사유 안내(90일·첫 로그인), 규칙 체크 목록, 밑줄 로그아웃 링크                                                                                                            |
| `/owner/password/setup?token=…`                     | `OwnerPasswordSetup`·`OwnerPasswordSetupExpired`·`OwnerPasswordSetupDone.dc.html` · 모바일 `OwnerMobilePassword…` 3장                | 만료·사용됨·잘못된 링크는 모두 Expired 화면. 버튼은 규칙을 다 맞춰야 활성                                                                                                |
| 사장님 공용 사이드바 (`(main)` 레이아웃)            | `OwnerOrders`·`OwnerStore`·`OwnerMenu.dc.html`의 `<nav>` · 모바일 `OwnerMobileDrawer.dc.html`(서랍)                                  | 세 장 모두 같은 구조. 맨 아래는 프로필 줄(이름 + 영업 상태) — 누르면 위로 메뉴가 열려 영업 켜기·끄기·로그아웃(`OwnerProfileMenu`·`OwnerProfileStates.dc.html`). 운영자는 이름 + "운영자 계정", 메뉴는 로그아웃만(`AdminProfileMenu.dc.html`). 폭은 태블릿 200px(시안), PC 240px(1024~)·280px(1280~), PC 메뉴 글자 16px(사용자 확인 후 정함). "주문 접수" 옆에 새 주문 수를 보여주고, 주문 접수가 아닌 화면에 새 주문이 오면 알림음 + "새 주문이 들어왔어요" 토스트(보기), 모바일은 ≡ 버튼에 빨간 점. 모바일(767px 이하)은 위쪽 바의 ≡ 버튼으로 여는 서랍 |
| `/owner/home` (홈) | `OwnerHome`·`OwnerHomeTablet` · 모바일 `OwnerMobileHome` (`.playwright-mcp/mock-dash/`). 매출 없음: `OwnerHomeEmpty`·`OwnerMobileHomeEmpty` (`.playwright-mcp/mock-more/`) | 로그인 뒤 첫 화면. 로고를 누르면 이동 |
| `/owner/sales?from=&to=` (매출 현황) | `OwnerSales` · 모바일 `OwnerMobileSales` (`mock-dash/`). `OwnerSalesDay`·`OwnerSales30`·`OwnerSalesPeriod`·`OwnerSalesEmpty` · 모바일 `OwnerMobileSalesDay`·`OwnerMobileSalesPeriod`·`OwnerMobileSalesPeriodError` (`mock-more/`) | 칩 4개, 직접 선택은 `Dialog`(모바일 바텀시트), 31일까지. 기간 창은 아래 "날짜·시간 선택" 시안으로 바뀜 |
| `/owner/settlements` (정산 내역) | `OwnerSettlement` · 모바일 `OwnerMobileSettlement` (`mock-dash/`). 매출 없음 `OwnerSettlementEmpty` (`mock-more/`) | 태블릿 시안 없음: PC 배치, 좁으면 표의 기간을 두 줄로 쓰고 칸 여백을 줄인다 |
| `/owner` (주문 접수 보드) | `OwnerOrders.dc.html` · 모바일 `OwnerMobileOrders.dc.html` | 상태별: `~SoundOff`(알림음 꺼짐)·`~Empty`(빈 칸)·`~Reconnecting`(연결 끊김). 첫 사용은 `OwnerOnboarding`·`OwnerMobileOnboarding`. 본문 최대 폭 1440px |
| `/owner` 수락 대화상자 | `OwnerAccept.dc.html` · 모바일 `OwnerMobileAccept.dc.html`(바텀시트) | |
| `/owner` 거절 사유 모달                             | `OwnerReject.dc.html` · 모바일 `OwnerMobileReject.dc.html`(바텀시트)                                                                 |                                                                                                                                                                          |
| `/owner?orderId=` 옆 패널(768px~) · `/owner/orders/{id}`(모바일) 주문 상세 | `OwnerOrdersDetailPanel`(조리 중)·`OwnerOrdersDetailNew`·`~Done`·`~Rejected` · 모바일 `OwnerMobileOrderDetail`·`~New`·`~Done`·`~Rejected` | `OwnerOrderDetail.dc.html`(태블릿 전체 화면)은 옆 패널로 대체. 조리 완료·거절하면 상세를 닫고 보드로 돌아간다. 수락하면 그대로 둔다 |
| `/owner/store` (가게 관리)                          | `OwnerStore.dc.html` · 모바일 `OwnerMobileStore.dc.html`. 가게 분류는 `OwnerStoreCategories`·`OwnerMobileStoreCategories.dc.html`                                                                             |                                                                                                                                                                          |
| `/owner/menu` (메뉴 관리) | `OwnerMenu.dc.html` · 모바일 `OwnerMobileMenu`·`OwnerMobileMenuEdit`·`OwnerMobileMenuDelete.dc.html` | 태블릿·PC는 오른쪽 패널(`?menuId=`, 추가는 `new`), 모바일은 `/owner/menu/new`·`/owner/menu/{id}` 화면. 판매 스위치는 켜짐(파랑) = 판매 중, 꺼짐(회색) = 품절, 즉시 반영(시안은 품절 스위치라 반대, 사용자 요청으로 바꿈). 대표 메뉴(ADR 0028): `OwnerMenuSignature`·`OwnerMobileMenuSignature`·`OwnerMobileMenuEditSignature`·`OwnerMobileMenuSignatureLimit` — 수정 폼의 판매 스위치 아래 "대표 메뉴" 스위치(즉시 반영, 10개면 잠금), 목록 이름 옆 "대표" 배지(자리가 좁으면 이름 아래 줄). 목록 줄이 좁으면(세로 태블릿·작은 휴대폰) 사진을 숨기고, 더 좁으면 판매 글자를 스위치 위로 올린다(시안 없음) |
| `/owner/menu` 카테고리·순서 | `OwnerMenuCategories`·`~Drag`·`~CategoryManage`·`~CategoryDelete`·`~OrderFailed` · 모바일 `OwnerMobileMenuCategories`·`~Drag`·`~CategoryManage`·`~CategoryDelete`·`~EditCategory` | 카테고리별 목록, 손잡이 끌기(키보드 Space·위·아래·Esc), 관리 창·삭제 확인, 저장 실패 토스트. 대화상자 여백·버튼 크기는 공용 `Dialog`·`Button`을 따른다 |
| 공통 상태 — 화면 불러오는 중 | `AdminLoading`·`AdminMobileLoading.dc.html` (메모 `aState`) | 공용 `PageLoading`: 본문 가운데 40px 파란 스피너 + 문구. 사장님·운영자 공용 |
| 공통 상태 — 날짜·시간 선택 | `CommonDatePickerPc`·`CommonDatePickerEndPc`·`CommonDatePickerTablet`·`CommonDatePickerMobile`(공지 시작·끝), `CommonDateRangePc`·`CommonDateRangeTablet`·`CommonDateRangeMobile`(매출 기간) (`mock-date/`, 메모 `sDateRule`) | 공용 `DateTimeField`·`Calendar` (ADR 0038). 768px 이상은 칸 아래, 미만은 바텀시트. "확인"을 눌러야 바뀐다. 1024~1279px 공지 화면은 시작·끝을 위아래로 놓는다(시안 없음) |
| 공통 상태 — 목록 기간 | `OwnerOrderHistoryDate`·`OwnerOrderHistoryPeriod` · 모바일 `OwnerMobileOrderHistoryDate`·`OwnerMobileOrderHistoryPeriod` | 공용 `PeriodField`·`PeriodDialog`. 지난 주문, 운영자 주문·로그인 이력·작업 기록·메일 발송 이력이 함께 쓴다. 빠른 버튼은 오늘·이번 달·지난달·전체, 직접 고르면 최대 1년. 768px 이상은 이름이 붙은 날짜 칸·찾기 칸·초기화 한 줄 아래에 상태 칩을 둔다(`AdminOrdersCompact`). 매출 현황은 칩과 31일 한도를 그대로 쓴다 |
| 공통 상태 — 엑셀 다운로드 | `OwnerSalesExcel`·`OwnerSettlementExcel`·`OwnerOrderHistoryExcel`·`AdminOrdersExcel` · 모바일 `OwnerMobileOrderHistoryExcel` | 공용 `ExcelPageHeader`. 매출 현황·정산 내역·지난 주문·운영자 주문 조회 머리 줄 오른쪽, 모바일은 위쪽 바 아이콘. 받을 내용이 없으면 잠근다. 버튼 크기는 `AdminOrdersCompact`를 따른다 |
| `/admin/login`, `/admin/password` | 사장님 로그인 보안 시안(`OwnerLogin`·`OwnerPasswordChange` 등) | 운영자도 같은 카드 배치 |
| 운영자 공용 레이아웃 (`(main)`) | PC `AdminOwners.dc.html`의 `<nav>` · 태블릿 `AdminTabletOwners` · 모바일 `AdminMobileDrawer.dc.html`(서랍) | 사장님과 같은 공용 레이아웃(`AppSidebarContent`·`AppMobileDrawer`·`AppMobileTopBar`). 메뉴는 `lib/constants/adminMenu.ts` — 사장님 관리·가게 조회·주문 조회·메일 관리·공지·이벤트·로그인 이력·작업 기록·공통 코드·시스템 설정 |
| `/admin/owners` (사장님 관리) | `AdminOwners`·`AdminOwnerRegister`·`AdminOwnerRegistered`·`AdminOwnerMailFailed.dc.html` · 태블릿 `AdminTabletOwners` · 모바일 `AdminMobileOwners`·`AdminMobileOwnerRegister` | `/admin`은 여기로 이동. 1280px 미만은 등록일 열 생략, 모바일은 카드. 날짜는 연도까지(`yyyy-MM-dd HH:mm`) 보여 준다. 등록은 `Dialog`(모바일 바텀시트) |
| `/admin/owners/{userId}` (사장님 상세) | `AdminOwnerDetail`·`AdminOwnerSuspend`·`AdminOwnerSuspended.dc.html` · 태블릿 `AdminTabletOwnerDetail` · 모바일 `AdminMobileOwnerDetail`·`AdminMobileOwnerSuspend` | 모바일 위쪽 바는 ← 뒤로가기 + 이름·상태 배지 |
| `/admin/mail/campaigns` (캠페인 목록) | `AdminMailCampaigns.dc.html` · 모바일 `AdminMobileMailCampaigns` | 메일 관리 메뉴의 첫 화면. 1280px 미만은 받는 사람 열 생략 |
| `/admin/mail/campaigns/new` · `/{id}` (작성·결과) | `AdminMailCampaignNew`·`Confirm`·`Delete`·`Result`·`ResultDelete.dc.html` · 모바일 `AdminMobileMailCampaignNew`·`Result` | `new`는 이름·템플릿만 고른다(시안 없음). 사장님 범위·모두에게 같은 값 입력도 시안 없음 |
| `/admin/mail/campaigns/{id}/recipients` (명단 확인) | `AdminMailCampaignUpload.dc.html` · 모바일 `AdminMobileMailCampaignUpload` | 확인이 필요한 줄이 먼저 |
| `/admin/mail/templates` (메일 템플릿 목록) | `AdminMailTemplates.dc.html` · 모바일 `AdminMobileMailTemplates` | 탭은 캠페인·템플릿·발송 이력 |
| `/admin/mail/templates/new`, 캠페인용 `/{templateCode}` | `AdminMailTemplateNew`·`TemplateDelete.dc.html` · 모바일 `AdminMobileMailTemplateNew` | 치환문자 추가 창은 시안 없음 |
| `/admin/mail/templates/{templateCode}` (수정·미리보기) | `AdminMailTemplateEdit`·`AdminMailPreview`·`AdminMailPreviewPhone.dc.html` · 모바일 `AdminMobileMailTemplateEdit`·`AdminMobileMailPreview` | 미리보기는 PC 창, 모바일 전체 화면. 모바일은 아래에 테스트 발송·저장 |
| `/admin/mail/histories` (발송 이력) | `AdminMailHistory.dc.html` · 모바일 `AdminMobileMailHistory` | 태블릿은 PC와 같은 표(1280px 미만은 이메일 열 생략), 모바일은 카드 |
| `/admin/logins` (로그인 이력) | `AdminLogins` · 모바일 `AdminMobileLogins` | 태블릿은 PC와 같은 표(1280px 미만은 이메일 열 생략) |
| `/admin/orders` (주문 조회) | `AdminOrdersCompact`(사장님·운영자 PC 크기 기준) · 모바일 `AdminMobileOrders` | 1280px 미만은 메뉴 열 생략. `?q=`로 검색어를 받으면 전체 기간. 환불 실패만 보기 `AdminOrdersRefundFailed` · 모바일 `AdminMobileOrdersRefundFailed` (항상 전체 기간) |
| `/admin/orders/{orderId}` (주문 상세) | `AdminOrderDetail` · 모바일 `AdminMobileOrderDetail` | 연락처·주소는 항상 가림. 환불 실패 `AdminOrderRefundFailed` · 모바일 `AdminMobileOrderRefundFailed` |
| `/admin/stores` (가게 조회) | `AdminStores` · 모바일 `AdminMobileStores` | 1280px 미만은 등록일 열 생략 |
| `/admin/stores/{storeId}` (가게 상세) | `AdminStoreDetail` | 태블릿·모바일은 시안 없음. 1024px 미만 한 칸 |
| `/owner/orders` (지난 주문) | `OwnerOrderHistoryDate` · 모바일 `OwnerMobileOrderHistoryDate` | 768px 이상은 옆 패널(`?orderId=`), 모바일은 `/owner/orders/{id}?from=history` |
| `/owner/home` 비밀번호 90일 안내 | `OwnerPasswordSoon`(7일 전부터)·`OwnerPasswordOver`(90일 지남)·`OwnerPasswordLater`(안내에서 들어온 변경 화면) · 모바일 `OwnerMobilePasswordOver` (`mock-idle/`) | 승인. 메모 `oPwRule` |
| 운영자 자동 로그아웃 (`(main)` 전체, `/admin/login`, `/admin/settings`) | `AdminIdleWarning`·`AdminLoginIdle`·`AdminSettingsIdle`·`AdminSettingsIdleEdit` · 모바일 `AdminMobileIdleWarning`·`AdminMobileSettingsIdle` (`mock-idle/`) | 승인. 1시간, 메모 `aIdleRule` |
| 공지 첨부파일 (`/admin/notices` 작성·수정, `/owner/notices`, 공지 모달) | `AdminNoticeEditFiles`·`AdminNoticeEditFilesError`·`OwnerNoticeFiles`·`OwnerNoticeListFiles` · 모바일 `AdminMobileNoticeEditFiles`·`OwnerMobileNoticeFiles`·`OwnerMobileNoticeListFiles` (`mock-nfile/`) | 승인. 파일 5개·10MB, 저장을 눌러야 반영 (ADR 0034) |
| 공지 읽음 표시 (`/owner/notices`, 왼쪽 메뉴) | `OwnerNoticeListUnread`·`OwnerHomeNoticeUnread` · 모바일 `OwnerMobileNoticeListUnread` (`mock-nread/`) | 승인. 안 읽음 = 파란 점 + 굵은 제목 (ADR 0034) |
| `/admin/login` 2차 인증 단계 (같은 주소) | `AdminOtpCode`·`AdminOtpCodeError`·`AdminOtpSetup`·`AdminOtpRecoveryCodes`·`AdminOtpRecovery` · 모바일 `AdminMobileOtpSetup`·`AdminMobileOtpCode` (`mock-opt/`) | 코드 → 복구 코드 → 연결 → 복구 코드 보기. 새로고침하면 처음부터. 잠기거나 시간이 지나면 로그인 화면으로 |
| `/admin/settings` 2차 인증 | `AdminSettings`·`AdminSettingsOtpConfirm` (`mock-opt/`) | 연결 전이면 확인 창 → 연결 창 → 복구 코드 창 → 켜짐. 연결·복구 코드 창과 끄기 확인 창은 시안 없음 |
| `/admin/ip-access` 접속 IP 관리 · 막힘 화면(`(main)` 전체, `/admin/login`) | `AdminIpAccess`·`AdminIpAccessEmpty`·`AdminIpAccessAdd`·`AdminIpAccessOn`·`AdminIpAccessDelete`·`AdminIpBlocked` · 모바일 `AdminMobileIpAccess`·`AdminMobileIpAccessAdd` | 승인. 메모 `aIpRule`. 태블릿은 PC와 같은 표(1280px 미만은 일시 열 생략). 메뉴 아이콘은 운영자·권한과 겹쳐 지구본으로 바꿈. 끄기 확인 창은 시안 없음(2차 인증 끄기와 같은 모양) |
| `/admin/codes` 공통 코드 | `AdminCodes`·`AdminCodeAdd`·`AdminCodesSearchEmpty` · 모바일 `AdminMobileCodes`·`AdminMobileCodeItems` (`mock-csearch/`) | 승인. 메모 `aCodeRule`. 모바일 항목 화면은 `/admin/codes/{groupCode}`. 이름 변경 창은 시안 없음(추가 창에서 코드 값을 뺀 모양) (ADR 0036) |
| `/admin/staff?tab=staff\|roles\|menus` 운영자·권한 | `AdminStaff`·`AdminStaffRegister`·`AdminStaffDetail`·`AdminStaffInvited`·`AdminStaffSuspended`·`AdminStaffScoped`·`AdminRoles`·`AdminRoleDeleteBlocked`·`AdminMenus`·`AdminMenuRename`·`AdminNoPermission` · 모바일 `AdminMobileStaff`·`AdminMobileStaffDetail`·`AdminMobileRoles`·`AdminMobileRoleEdit`·`AdminMobileMenus` (`mock-level/`) | 승인. 메뉴 탭은 마스터만. 권한이 없는 메뉴 주소는 `AdminNoPermission`. 설정 화면 `/admin/password/setup`은 사장님 것과 같은 모양 (ADR 0037) |
| `/admin/staff` 운영자·권한 (운영자·권한·메뉴 탭) | `AdminStaff`·`AdminStaffRegister`·`AdminStaffDetail`·`AdminStaffInvited`·`AdminStaffSuspended`·`AdminStaffScoped`·`AdminRoles`·`AdminRoleDeleteBlocked`·`AdminMenus`·`AdminMenuRename`·`AdminNoPermission` · 모바일 `AdminMobileStaff`·`AdminMobileStaffDetail`·`AdminMobileRoles`·`AdminMobileRoleEdit`·`AdminMobileMenus` (`mock-level/`) | 승인. 메모 `aRoleRule` |
| `/admin/notices` (공지·이벤트 목록) | `AdminNotices` · 모바일 `AdminMobileNotices` (`.playwright-mcp/mock-opt/`) | 1280px 미만은 작성자 열 생략, 게시 기간은 두 줄. 모바일은 카드, 추가는 위쪽 바 + |
| `/admin/notices/new` · `/{noticeId}` (작성·수정) | `AdminNoticeEdit` · 모바일 `AdminMobileNoticeEdit` (`mock-opt/`) | 1024px 이상은 오른쪽 미리보기, 미만은 "미리보기" 버튼 → `Dialog`. 새 공지 사진은 저장할 때 올린다 |
| `/owner/home` 공지 모달 | `OwnerNotice`·`OwnerNoticeEvent` · 모바일 `OwnerMobileNotice` (`mock-opt/`) | 게시 중·모달 공지 최대 5개를 한 창에서 넘긴다. "닫기"(Esc)는 다음 로그인까지, "오늘 하루 보지 않기"는 서울 자정까지 (ADR 0032) |
| `/owner/notices` (공지·이벤트) | `OwnerNoticeList` · 모바일 `OwnerMobileNoticeList` (`mock-opt/`) | 768px 이상은 목록 + 내용, 모바일은 눌러서 창. 끝난 공지는 "종료" 배지 |
| `/login` 손님 로그인                                | `Login.dc.html` · PC `LoginWeb.dc.html`                                                                                              | 태블릿(768~)도 PC와 같은 가운데 카드. 사장님 로그인 링크는 두지 않는다(사장님·운영자 화면은 손님에게 노출하지 않음). 버튼은 `lib/constants/socialLogin.ts`               |
| `/` 가게 목록 | `StoreList`·`StoreListCart`·`StoreListEmpty`·`StoreListWeb.dc.html`                                                                                  | 장바구니 아이콘에 담은 개수를 보인다(0개면 없음). 가게 상세의 고정 머리 줄도 같다                                                                                                                                                                          |
| `/stores/{storeId}` 가게 상세 · 메뉴 담기 | `StoreDetail`·`StoreDetailSticky`·`StoreDetailWeb` · 담기 `MenuAddSheet`·`CustomerMenuOptionSelect` | 대표 메뉴를 맨 위에 모은다. 카테고리 탭은 스크롤해도 위에 붙는다 |
| `/cart` 장바구니 · `/checkout` 주문서 | `Cart`·`CartMinimum`(최소 금액 미달)·`CartOtherStore`(다른 가게 메뉴) · `LoginSheet` · `Checkout`·`CheckoutWeb` | 금액은 서버가 계산한 값만 보여 준다. 결제 수단·약관은 토스가 그린다 |
| `/payments/success` 결제 결과 · `/payments/fail` 결제창 실패 | `Main`(승인 중)·`PayResultSuccess`·`PayResultFail`·`PayResultPending`(확인 지연) | "돈은 빠져나가지 않았다"는 승인되지 않은 것이 확실할 때만 쓴다 (ADR 0039) |
| `/orders/{orderNo}` 주문 상태 · 거절 · `/orders` 내역 · 취소 | `OrderStatus`·`OrderRejected`·`OrderHistory`·`CancelSheet.dc.html` | 환불이 있는 취소 주문은 주문·배달 정보 대신 환불 금액·수단을 보여 준다. "주문 취소" 버튼(`PAID`)은 시안 없음: 화면 아래 회색 `large` 버튼 |
| `/my` 내 정보 · 닉네임 변경 | `MyPageLegal`·`MyPage`·`MyNickname.dc.html` | 시안의 결제 카드 줄은 기능을 만들 때 넣는다. PC는 머리글 메뉴에서 들어온다 |
| `/my/withdraw` 회원 탈퇴 | `Withdraw`·`WithdrawReady`·`WithdrawBlocked`·`WithdrawDone.dc.html` | 진행 중인 주문이나 환불이 있으면 `WithdrawBlocked` |
| `/terms` 이용약관 · `/privacy` 개인정보 처리방침 | `Terms`·`Privacy.dc.html` · PC `TermsWeb.dc.html` | 로그인 없이 본다. 운영자 이름·이메일·시행일은 `lib/constants/service.ts` |
| 손님 푸터 | PC `FooterStreet.dc.html` · 모바일 `FooterMobile.dc.html` | 1024px 미만은 가게 목록 맨 아래에만 둔다. `FooterColumns`·`FooterBlue`는 쓰지 않는다. 시안 아래쪽의 테스트 서비스 안내 문구는 뺀다(2026-12-25 사용자 결정) |
| `/my/addresses` 배송지 관리 · `/new` 추가 · `/{userAddressId}` 수정 | `MyAddresses`·`MyAddressEdit`·`MyAddressSearch.dc.html` | 주소 검색은 카카오가 그리는 화면을 `Dialog`에 넣는다. 빈 목록·삭제 확인은 공용 `EmptyState`·`ConfirmDialog` |
| `/my/reviews` 쓴 리뷰 · `/writable` 쓸 수 있는 리뷰 · `/new/{orderNo}` 쓰기 · `/{reviewId}` 수정 | `MyReviews`·`ReviewWrite.dc.html` | 수정은 쓰기와 같은 화면이다. `/orders`의 쓸 수 있는 주문에도 "리뷰 쓰기"를 둔다 |
| `/stores/{storeId}/reviews` 가게 리뷰 | `StoreReviews.dc.html` | 가게 상세의 별점을 누르면 온다. 리뷰가 없는 가게는 별점을 숨긴다 |
| `/checkout` 배송지 고르기 | `CheckoutAddressPick`·`CheckoutNoAddress`(저장한 배송지 없음) | 저장한 배송지가 없으면 주소 검색으로 채우고 "배송지로 저장"을 더한다 |
| 불러오기 실패                                       | `LoadError.dc.html`                                                                                                                  |                                                                                                                                                                          |

## 반응형 기준 (손님 화면)

국내 대표 커머스(쿠팡·마켓컬리·무신사·요기요 웹)의 공통 패턴을 따른다.

| 화면 폭                      | 이름   | 배치                                                |
| ---------------------------- | ------ | --------------------------------------------------- |
| ~767px                       | 모바일 | 단일 열, 하단 탭 메뉴, 화면 아래 고정 버튼          |
| 768~1023px                   | 태블릿 | 모바일 배치를 넓게. 가게 카드는 2열                 |
| 1024px~ (콘텐츠 최대 1200px) | PC     | 위쪽 가로 메뉴(하단 탭 대신), 화면별 배치는 아래 표 |

| 화면                       | PC 배치                                                             |
| -------------------------- | ------------------------------------------------------------------- |
| C2 가게 목록               | 카드 그리드 3열 이상, 카테고리 칩 줄바꿈                            |
| C3 가게 상세 + C4 장바구니 | 왼쪽 메뉴 목록 + **오른쪽 장바구니 고정 패널** (C4가 패널로 합쳐짐) |
| C5 주문서                  | 왼쪽 입력 + **오른쪽 결제 금액 고정 패널**                          |
| C6·C7·C8·C9·C10·C11·C15, 상태 화면 | 가운데 단일 열 (최대 폭 560px), 모바일 구조 그대로                  |

## 공통 상태

모든 목록·조회 화면은 아래 상태를 함께 디자인한다.

| 상태      | 설명                                       |
| --------- | ------------------------------------------ |
| 로딩      | 데이터를 불러오는 중                       |
| 비어 있음 | 결과가 0건일 때 안내 문구와 다음 행동 버튼 |
| 오류      | 불러오기 실패, 다시 시도 버튼              |

## 손님 — 모바일 기준 (`/`)

| #   | 화면             | 꼭 들어갈 상태                                                   |
| --- | ---------------- | ---------------------------------------------------------------- |
| C1  | 로그인           | 카카오·네이버·구글 버튼                                          |
| C2  | 홈 · 가게 목록   | 카테고리 필터(`STORE_CATEGORY`), 영업 종료 가게 표시             |
| C3  | 가게 상세 · 메뉴 | 품절 메뉴 표시, 다른 가게 메뉴를 담으려 할 때 장바구니 교체 안내 |
| C4  | 장바구니         | 수량 변경, 최소 주문 금액 미달                                   |
| C5  | 주문서           | 배송지·상세주소·연락처·요청사항 입력, 최종 금액                  |
| C6  | 결제 결과        | **승인 처리 중 / 성공 / 실패**                                   |
| C7  | 주문 상태        | 결제 완료 → 수락 → 조리 중 → 완료, **가게 거절 시 환불 안내**    |
| C8  | 주문 내역        | 주문 목록, 환불 진행 상태                                        |
| C9  | 주문 취소 (모달) | 취소 사유 선택(`CANCEL_REASON`), 기타 선택 시 직접 입력          |
| C10 | 내 정보          | 닉네임 변경(바텀시트), 배송지 관리, 약관, 로그아웃, 회원 탈퇴    |
| C11 | 배송지           | 목록(기본 배지), 추가·수정, 주소 검색, 주문서에서 고르기         |
| C12 | 결제 카드 관리   | 토스 브랜드페이 창 — 다음 작업                                   |
| C13 | 리뷰             | 내 리뷰, 쓰기, 가게 리뷰                                         |
| C14 | 약관·처리방침    | 이용약관, 개인정보 처리방침                                      |
| C15 | 회원 탈퇴        | 안내와 확인, 진행 중인 주문이 있을 때, 완료                      |

## 사장님 — 태블릿 기준 (`/owner`)

| #   | 화면             | 꼭 들어갈 상태                                                               |
| --- | ---------------- | ---------------------------------------------------------------------------- |
| O1  | 로그인           | 이메일 + 비밀번호, 로그인 실패                                               |
| O2  | 주문 접수 보드   | **신규 주문 강조**, 수락·거절 버튼, 상태별 칸(신규 / 조리 중 / 완료)         |
| O3  | 거절 사유 (모달) | 사유 선택(`REJECT_REASON`) → 자동 환불 안내                                  |
| O4  | 주문 상세        | 메뉴·금액, 배송지(조리 완료 전까지 전체 표시)·연락처(마스킹), 조리 상태 변경 |
| O5  | 가게 관리        | 영업 켜기·끄기, 대표 사진 업로드, 가게 분류                                  |
| O6  | 메뉴 관리        | 메뉴 등록·수정, 사진 업로드, 품절 켜기·끄기                                  |

## 운영자 — PC 기준 (`/admin`)

5단계 직전에 같은 디자인 시스템으로 따로 진행한다.
