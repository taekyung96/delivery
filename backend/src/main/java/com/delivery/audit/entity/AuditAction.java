package com.delivery.audit.entity;

import lombok.Getter;

/** 작업 기록에 남기는 작업 종류. */
@Getter
public enum AuditAction {

    OWNER_REGISTER("사장님 등록", Group.ACCOUNT),
    OWNER_SETUP_LINK_RESEND("설정 링크 재발송", Group.ACCOUNT),
    ACCOUNT_SUSPEND("계정 정지", Group.ACCOUNT),
    ACCOUNT_ACTIVATE("정지 해제", Group.ACCOUNT),
    ADMIN_REGISTER("운영자 등록", Group.ACCOUNT),
    ADMIN_ROLE_CHANGE("운영자 권한 변경", Group.ACCOUNT),
    OTP_REGISTER("인증 앱 연결", Group.ACCOUNT),
    OTP_RECOVERY("복구 코드 로그인", Group.ACCOUNT),
    TEMPLATE_CREATE("템플릿 등록", Group.MAIL),
    TEMPLATE_UPDATE("템플릿 수정", Group.MAIL),
    TEMPLATE_DELETE("템플릿 삭제", Group.MAIL),
    MAIL_SEND("메일 보내기", Group.MAIL),
    MAIL_RESEND_FAILED("실패 다시 보내기", Group.MAIL),
    CAMPAIGN_DELETE("캠페인 삭제", Group.MAIL),
    MAIL_EXCEL_DOWNLOAD("엑셀 다운로드", Group.MAIL),
    NOTICE_CREATE("공지 등록", Group.NOTICE),
    NOTICE_UPDATE("공지 수정", Group.NOTICE),
    NOTICE_DELETE("공지 삭제", Group.NOTICE),
    NOTICE_FILE_ADD("공지 첨부 추가", Group.NOTICE),
    NOTICE_FILE_REMOVE("공지 첨부 빼기", Group.NOTICE),
    REFUND_RETRY("환불 다시 시도", Group.ORDER),
    ORDER_EXCEL_DOWNLOAD("엑셀 다운로드", Group.ORDER),
    SETTING_CHANGE("설정 변경", Group.SETTING),
    CODE_CREATE("코드 추가", Group.SETTING),
    CODE_UPDATE("코드 수정", Group.SETTING),
    ROLE_CREATE("권한 만들기", Group.SETTING),
    ROLE_UPDATE("권한 수정", Group.SETTING),
    ROLE_DELETE("권한 삭제", Group.SETTING),
    MENU_CHANGE("메뉴 변경", Group.SETTING),
    IP_ADD("접속 IP 추가", Group.SETTING),
    IP_DELETE("접속 IP 삭제", Group.SETTING);

    /** 화면의 필터 묶음. */
    public enum Group {
        ACCOUNT, MAIL, NOTICE, ORDER, SETTING
    }

    private final String label;
    private final Group group;

    AuditAction(String label, Group group) {
        this.label = label;
        this.group = group;
    }
}
