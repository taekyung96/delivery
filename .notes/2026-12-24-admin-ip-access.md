# 운영자 접속 IP 관리

- 시안: `AdminIpAccess`, `AdminIpAccessEmpty`, `AdminIpAccessAdd`, `AdminIpAccessOn`, `AdminIpAccessDelete`, `AdminIpBlocked`, `AdminMobileIpAccess`, `AdminMobileIpAccessAdd` (`.dc.html`, 2026-12-24 승인)
- 결정 기록: ADR 0045

## 규칙

1. 마스터만 보고 바꾼다. 처음에는 꺼짐.
2. 켜면 운영자 로그인·2차 인증·비밀번호 변경·모든 운영자 API를 막는다. 손님·사장님은 막지 않는다.
3. IP 하나 또는 대역(IPv4 `/16`~, IPv6 `/32`~). 대역은 시작 주소로 고쳐 저장한다.
4. 내 IP가 목록에 없으면 켤 수 없다. 켜져 있는 동안 내 IP가 든 항목은 지울 수 없다.
5. 추가·삭제·켜기·끄기는 작업 기록에 남긴다(IP는 가려서).

## 할 일

- [x] V31: `tb_admin_allowed_ip`, 설정 `ADMIN_IP_RESTRICTED`, 메뉴 `IP_ACCESS`
- [x] `ipaccess` 도메인, 인터셉터·로그인·2차 인증·비밀번호 변경 차단
- [x] 화면 `/admin/ip-access`, 막힘 화면
- [x] 문서: ADR 0045, API, 스키마, 화면 목록
- [x] 시안과 같은 폭으로 캡처해 대조
