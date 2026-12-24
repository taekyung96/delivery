# 손님 탈퇴·약관·푸터 (2026-12-25)

결정: ADR 0047. 시안: `FooterStreet`, `FooterMobile`, `Terms`, `TermsWeb`, `Privacy`, `MyPageLegal`, `Withdraw`, `WithdrawReady`, `WithdrawBlocked`, `WithdrawDone` (`.dc.html`)

- [x] V32: `WITHDRAWN` 상태, 탈퇴 일시, 주문 배송지 NULL 허용
- [x] `DELETE /api/my`, `GET /api/orders?unfinished=true`
- [x] 매일 정리 작업
- [x] 리뷰의 "탈퇴한 회원" 표시
- [x] 화면: 푸터, 약관 2개, 내 정보 메뉴, 탈퇴
- [x] 단위·통합 테스트, lint·build, 시안 대조(390·768·1280)
