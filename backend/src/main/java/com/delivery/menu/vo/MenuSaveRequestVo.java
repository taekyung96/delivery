package com.delivery.menu.vo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 메뉴 추가·수정 요청.
 *
 * @param menuName        메뉴 이름 — 서버에서 앞뒤 공백을 지우고 1~50자인지 확인한다 (D7)
 * @param menuDescription 메뉴 설명 — 선택 입력, 앞뒤 공백을 지우고 0~100자인지 확인한다. 비면 저장하지 않는다 (D7)
 * @param menuPrice       가격(원) — 0~1,000,000 정수 (D7)
 * @param menuCategoryId  카테고리 ID — 선택 입력, 없으면 "분류 없음"
 */
public record MenuSaveRequestVo(
        @NotBlank String menuName,
        String menuDescription,
        @NotNull @Min(0) @Max(1_000_000) Long menuPrice,
        Long menuCategoryId) {
}
