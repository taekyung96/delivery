package com.delivery.store.vo;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * 가게 기본 정보·주문 조건 저장 요청. 가게가 없으면 생성하고 있으면 수정한다 (D1).
 *
 * @param storeName       가게 이름 — 서버에서 앞뒤 공백을 지우고 1~50자인지 확인한다
 * @param categoryCodes   가게 분류 1~3개 — 코드 그룹 STORE_CATEGORY의 코드 (ADR 0024). 새로 더하는 분류는 사용 중이어야 한다
 * @param minOrderAmount  최소 주문 금액(원) — 0~1,000,000 (D9)
 * @param deliveryFee     배달팁(원) — 0~100,000 (D9)
 */
public record StoreSaveRequestVo(
        @NotBlank String storeName,
        @NotEmpty @Size(max = 3) Set<@NotBlank String> categoryCodes,
        @NotNull @Min(0) @Max(1_000_000) Long minOrderAmount,
        @NotNull @Min(0) @Max(100_000) Long deliveryFee) {
}
