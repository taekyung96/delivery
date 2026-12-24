package com.delivery.review.vo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 리뷰 수정 요청. 내용은 앞뒤 공백을 뗀 10~500자다.
 */
public record ReviewChangeRequestVo(
        @NotNull @Min(1) @Max(5) Integer rating,
        @NotNull @Pattern(regexp = CONTENT_PATTERN) String content) {

    /** 줄바꿈을 포함한 10~500자. PostgreSQL이 저장하지 못하는 NUL 문자는 막는다. */
    static final String CONTENT_PATTERN = "[^\\x00]{10,500}";

    public ReviewChangeRequestVo {
        content = content == null ? null : content.strip();
    }
}
