package com.delivery.menu.vo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 메뉴 추가·수정 요청.
 *
 * @param menuName        메뉴 이름 — 서버에서 앞뒤 공백을 지우고 1~50자인지 확인한다 (D7)
 * @param menuDescription 메뉴 설명 — 선택 입력, 앞뒤 공백을 지우고 0~100자인지 확인한다. 비면 저장하지 않는다 (D7)
 * @param menuPrice       가격(원) — 0~1,000,000 정수 (D7)
 * @param menuCategoryId  카테고리 ID — 선택 입력, 없으면 "분류 없음"
 * @param optionGroups    옵션 그룹 전체(배열 순서가 표시 순서) — null이면 그대로 두고, []이면 모두 지운다
 */
public record MenuSaveRequestVo(
        @NotBlank String menuName,
        String menuDescription,
        @NotNull @Min(0) @Max(1_000_000) Long menuPrice,
        Long menuCategoryId,
        @Size(max = 10) List<@NotNull @Valid OptionGroup> optionGroups) {

    /** menuOptionGroupId가 null이면 새 그룹. 이름 길이·중복과 최대 선택 수 상한은 서비스가 확인한다. */
    public record OptionGroup(
            Long menuOptionGroupId,
            @NotBlank String optionGroupName,
            @NotNull Boolean required,
            @NotNull @Min(1) Integer maxSelectCount,
            @NotNull @Size(min = 1, max = 30) List<@NotNull @Valid Option> options) {
    }

    /** menuOptionId가 null이면 새 선택지. */
    public record Option(
            Long menuOptionId,
            @NotBlank String optionName,
            @NotNull @Min(0) @Max(1_000_000) Long extraAmount) {
    }
}
