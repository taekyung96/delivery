package com.delivery.mail.entity;

/** 캠페인 상태. */
public enum CampaignStatus {
    DRAFT("작성 중"),
    SENDING("보내는 중"),
    DONE("완료");

    private final String label;

    CampaignStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
