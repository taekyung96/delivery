# 손님 내 정보·배송지 (1차)

- 시안: `MyPage`·`MyNickname`·`MyAddresses`·`MyAddressEdit`·`MyAddressSearch`·`CheckoutAddressPick.dc.html`, 규칙 메모 `cMyRule`
- 이번 범위: 내 정보, 닉네임, 로그아웃, 배송지, 주문서에서 배송지 고르기
- 다음 PR: 리뷰(C13), 결제 카드(C12, 토스 브랜드페이). 만들기 전까지 내 정보에 두 메뉴를 보여 주지 않는다

## 백엔드

- `V29` `tb_user_address`: 이름, 주소·상세·연락처(`_enc`), `default_yn`. 기본은 회원당 1개(부분 unique index)
- `/api/my/**` 손님 전용
    - `GET /api/my`, `PUT /api/my/name`
    - `GET·POST /api/my/addresses`, `GET·PUT·DELETE /{userAddressId}`, `PUT /{userAddressId}/default`
- 배송지 쓰기는 회원 행을 잠그고 처리한다(10곳 제한, 기본 1개)
- 목록 연락처는 가림, 한 건 조회(수정·주문)만 전체

## 프론트

- `/my`, `/my/addresses`, `/my/addresses/new`, `/my/addresses/{id}`
- 주문서: 저장한 배송지가 있으면 고르기, 없으면 직접 입력 + "배송지로 저장"
- 주소 검색: 카카오 우편번호 서비스(키 없음)를 공용 `Dialog` 안에 끼워 넣는다

## 확인

- [x] 백엔드 `build`, `integrationTest`
- [x] 프론트 `lint`, `build`
- [x] 390·1280px 시안 대조
