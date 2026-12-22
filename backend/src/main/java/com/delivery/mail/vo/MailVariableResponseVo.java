package com.delivery.mail.vo;

/** 치환문자 1개. subjectAllowed는 제목에도 쓸 수 있는지, required는 값(시스템 링크는 버튼)이 꼭 있어야 하는지. */
public record MailVariableResponseVo(String key, String label, String sample, boolean subjectAllowed, boolean required, String defaultValue) {
}
