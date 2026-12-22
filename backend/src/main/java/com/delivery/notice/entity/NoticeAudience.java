package com.delivery.notice.entity;

import lombok.Getter;

/** 공지를 받는 사람. */
@Getter
public enum NoticeAudience {

    OWNER("사장님"),
    CUSTOMER("손님"),
    ALL("모두");

    private final String label;

    NoticeAudience(String label) {
        this.label = label;
    }
}
