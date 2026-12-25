# 엑셀 다운로드 (ADR 0048)

- 시안: `OwnerSalesExcel`, `OwnerSettlementExcel`, `OwnerOrderHistoryExcel`, `OwnerMobileOrderHistoryExcel`, `AdminOrdersExcel`
- 버튼 크기는 `AdminOrdersCompact`를 따른다(마우스 PC 40px).
- 백엔드: V33 `tb_owner_download_log`, `ExcelUtils`(메일 명단과 공용), `/file` API 4개, 1년 보관
- 프론트: `ExcelPageHeader`(PC 머리 줄 버튼, 모바일 위쪽 바 아이콘)를 4곳에 사용
- 받을 내용이 없으면 버튼을 잠근다. 매출 현황은 완료된 주문이 0건이면 잠근다.
- 하지 않은 것: 사장님 기록을 보는 화면
