package com.delivery.review.vo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 리뷰 쓰기 요청. 내용은 앞뒤 공백을 뗀 10~500자다.
 */
public record ReviewWriteRequestVo(
        @NotBlank String orderNo,
        @NotNull @Min(1) @Max(5) Integer rating,
        @NotNull @Pattern(regexp = ReviewChangeRequestVo.CONTENT_PATTERN) String content) {

    public ReviewWriteRequestVo {
        content = content == null ? null : content.strip();
    }
}
