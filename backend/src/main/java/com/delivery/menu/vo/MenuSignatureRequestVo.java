package com.delivery.menu.vo;

/**
 * 대표 메뉴 켜기·끄기 요청. 저장 버튼과 무관하게 즉시 반영한다.
 */
public record MenuSignatureRequestVo(boolean signature) {
}
