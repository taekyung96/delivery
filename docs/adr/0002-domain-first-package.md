# 0002. 도메인 먼저 패키지 구조 + 계층형 이름

- 상태: 확정
- 날짜: 2026-12-15

## 배경

백엔드 패키지를 "계층 먼저(`controller/order`)"로 나눌지 "도메인 먼저(`order/controller`)"로 나눌지, 계층 이름을 역할형(`api`, `application`, `query`)으로 할지 익숙한 계층형(`controller`, `service`, `mapper`)으로 할지 정해야 했다.

## 결정

- **도메인 먼저, 그 안에 계층**으로 나눈다: `order/controller`, `order/service`, `order/service/impl`, `order/repository`, `order/mapper`, `order/entity`, `order/vo`
- 계층 이름은 기존에 계속 써 온 `controller → service → serviceImpl → mapper` 흐름을 따른다.
- 공통 코드는 `global/`(`response`, `exception`, `config`)에 둔다.
- 이름 규칙: `~ApiController`, `~WebhookController`, `~Service`, `~ServiceImpl`, `~Repository`, `~Mapper`, `~Entity`, `~RequestVo` / `~ResponseVo` / `~RowVo`

## 이유

- 결제 도메인은 클래스가 많아진다. 한 도메인의 파일이 한 폴더에 모여 있어야 수정 범위를 파악하기 쉽다.
- 계층형 이름은 손에 익어 있어 실수가 적다.
- 컨트롤러에 `Api`를 붙여, 사람이 아닌 외부 시스템이 호출하는 웹훅 컨트롤러(`PaymentWebhookController`)와 이름으로 구분한다.

## 결과

- 다른 도메인의 Repository·Mapper는 직접 부르지 않고 Service 인터페이스를 통해 접근한다.
- 규칙 위치: `.claude/rules/backend.md` — 네이밍, 패키지 구조
