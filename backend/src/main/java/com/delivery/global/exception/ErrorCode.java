package com.delivery.global.exception;

import org.springframework.http.HttpStatus;

/**
 * 공통 에러 코드. HTTP 상태와 기본 메시지를 함께 가진다.
 */
public enum ErrorCode {

    INVALID_INPUT(HttpStatus.BAD_REQUEST, "입력값을 확인해 주세요"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "로그인이 필요해요"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없어요"),
    LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 맞지 않아요"),
    LOGIN_LOCKED(HttpStatus.LOCKED, "로그인을 잠시 할 수 없어요"),
    LOGIN_TOO_MANY_ATTEMPTS(HttpStatus.TOO_MANY_REQUESTS, "로그인을 너무 많이 시도했어요. 10분 뒤에 다시 시도해 주세요"),
    PASSWORD_POLICY_VIOLATION(HttpStatus.BAD_REQUEST,
            "비밀번호 조합 규칙에 맞지 않아요 (영문 대문자·소문자·숫자·특수문자 중 3종 이상이면 8자 이상, 2종 이상이면 10자 이상)"),
    PASSWORD_CHANGE_REQUIRED(HttpStatus.FORBIDDEN, "비밀번호를 먼저 바꿔 주세요"),
    PASSWORD_SAME_AS_CURRENT(HttpStatus.BAD_REQUEST, "현재 비밀번호와 같아요"),
    PASSWORD_REUSED(HttpStatus.BAD_REQUEST, "최근에 쓴 비밀번호는 다시 쓸 수 없어요"),
    CURRENT_PASSWORD_MISMATCH(HttpStatus.BAD_REQUEST, "현재 비밀번호가 맞지 않아요"),
    OTP_MISMATCH(HttpStatus.UNAUTHORIZED, "코드가 맞지 않아요"),
    OTP_SESSION_EXPIRED(HttpStatus.UNAUTHORIZED, "시간이 지났어요. 다시 로그인해 주세요"),
    OTP_NOT_REGISTERED(HttpStatus.CONFLICT, "내 인증 앱부터 연결해 주세요"),
    MENU_FORBIDDEN(HttpStatus.FORBIDDEN, "이 메뉴를 쓸 권한이 없어요"),
    IP_NOT_ALLOWED(HttpStatus.FORBIDDEN, "이 IP에서는 접속할 수 없어요"),
    IP_NOT_LISTED(HttpStatus.CONFLICT, "제한을 켜려면 내 IP를 먼저 추가해 주세요"),
    IP_IN_USE(HttpStatus.CONFLICT, "지금 내 IP는 제한을 끄면 삭제할 수 있어요"),
    IP_DUPLICATED(HttpStatus.CONFLICT, "이미 추가한 IP예요"),
    ROLE_IN_USE(HttpStatus.CONFLICT, "이 권한을 쓰는 운영자가 있어요"),
    ROLE_NAME_DUPLICATED(HttpStatus.CONFLICT, "같은 이름의 권한이 있어요"),
    ACCOUNT_SUSPENDED(HttpStatus.FORBIDDEN, "이용이 정지된 계정이에요"),
    INVALID_SETUP_TOKEN(HttpStatus.BAD_REQUEST, "링크가 만료됐거나 이미 사용됐어요"),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "다시 로그인해 주세요"),
    SESSION_IDLE(HttpStatus.UNAUTHORIZED, "오랫동안 사용하지 않아 로그아웃했어요"),
    CSRF_INVALID(HttpStatus.FORBIDDEN, "요청이 만료됐어요. 다시 시도해 주세요"),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 등록된 이메일이에요"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "대상을 찾을 수 없어요"),
    STORE_NOT_FOUND(HttpStatus.NOT_FOUND, "가게 정보를 먼저 저장해 주세요"),
    MENU_NOT_FOUND(HttpStatus.NOT_FOUND, "메뉴를 찾을 수 없어요"),
    MENU_CATEGORY_NOT_FOUND(HttpStatus.NOT_FOUND, "카테고리를 찾을 수 없어요"),
    MENU_CATEGORY_DUPLICATED(HttpStatus.CONFLICT, "같은 이름의 카테고리가 있어요"),
    MENU_SIGNATURE_LIMIT(HttpStatus.CONFLICT, "대표 메뉴는 10개까지 고를 수 있어요"),
    MENU_LIST_CHANGED(HttpStatus.CONFLICT, "메뉴가 바뀌었어요. 다시 불러올게요"),
    ADDRESS_NOT_FOUND(HttpStatus.NOT_FOUND, "배송지를 찾을 수 없어요"),
    ADDRESS_LIMIT(HttpStatus.CONFLICT, "배송지는 10곳까지 저장할 수 있어요"),
    REVIEW_NOT_FOUND(HttpStatus.NOT_FOUND, "리뷰를 찾을 수 없어요"),
    REVIEW_NOT_WRITABLE(HttpStatus.CONFLICT, "리뷰를 쓸 수 없는 주문이에요"),
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "주문을 찾을 수 없어요"),
    ORDER_ALREADY_CHANGED(HttpStatus.CONFLICT, "이미 처리된 주문이에요"),
    STORE_CLOSED(HttpStatus.CONFLICT, "지금은 주문을 받지 않는 가게예요"),
    CART_CHANGED(HttpStatus.CONFLICT, "주문할 수 없는 메뉴가 있어요. 장바구니를 확인해 주세요"),
    MIN_ORDER_AMOUNT(HttpStatus.CONFLICT, "최소 주문 금액을 채워 주세요"),
    ORDER_AMOUNT_CHANGED(HttpStatus.CONFLICT, "금액이 바뀌었어요. 다시 확인해 주세요"),
    PAYMENT_AMOUNT_MISMATCH(HttpStatus.BAD_REQUEST, "결제 금액이 주문 금액과 달라요"),
    WITHDRAW_BLOCKED(HttpStatus.CONFLICT, "진행 중인 주문이나 환불이 끝나면 탈퇴할 수 있어요"),
    REFUND_NOT_REQUIRED(HttpStatus.CONFLICT, "환불할 결제가 없는 주문이에요"),
    CODE_DUPLICATED(HttpStatus.CONFLICT, "이미 있는 코드 값이에요"),
    CODE_LAST_ACTIVE(HttpStatus.CONFLICT, "사용 중인 항목이 하나는 있어야 해요"),
    CODE_LIST_CHANGED(HttpStatus.CONFLICT, "항목이 바뀌었어요. 다시 불러올게요"),
    MAIL_TEMPLATE_CHANGED(HttpStatus.CONFLICT, "다른 운영자가 먼저 고쳤어요"),
    MAIL_CAMPAIGN_CHANGED(HttpStatus.CONFLICT, "내용이 바뀌었어요. 다시 확인해 주세요"),
    MAIL_CAMPAIGN_STATE(HttpStatus.CONFLICT, "지금 상태에서는 할 수 없어요"),
    MAIL_DAILY_LIMIT(HttpStatus.CONFLICT, "하루에 보낼 수 있는 수를 넘었어요"),
    NOTICE_NOT_FOUND(HttpStatus.NOT_FOUND, "공지를 찾을 수 없어요"),
    NOTICE_CHANGED(HttpStatus.CONFLICT, "다른 운영자가 먼저 고쳤어요"),
    IDEMPOTENCY_KEY_REQUIRED(HttpStatus.BAD_REQUEST, "요청을 확인할 수 없어요. 화면을 새로 고친 뒤 다시 시도해 주세요"),
    REQUEST_IN_PROGRESS(HttpStatus.CONFLICT, "같은 요청을 처리하고 있어요. 잠시 후 다시 확인해 주세요"),
    IDEMPOTENCY_KEY_CONFLICT(HttpStatus.UNPROCESSABLE_CONTENT,
            "다른 요청에 쓴 키예요. 화면을 새로 고친 뒤 다시 시도해 주세요"),
    INVALID_FILE_TYPE(HttpStatus.BAD_REQUEST, "jpg·png·webp 사진만 올릴 수 있어요"),
    FILE_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "파일이 너무 커요"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식이에요"),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 요청 형식이에요"),
    NOT_ACCEPTABLE(HttpStatus.NOT_ACCEPTABLE, "지원하지 않는 응답 형식이에요"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 오류가 발생했어요");

    private final HttpStatus httpStatus;
    private final String message;

    ErrorCode(HttpStatus httpStatus, String message) {
        this.httpStatus = httpStatus;
        this.message = message;
    }

    public String getCode() {
        return name();
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getMessage() {
        return message;
    }
}
