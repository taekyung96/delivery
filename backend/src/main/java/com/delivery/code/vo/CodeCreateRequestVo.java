package com.delivery.code.vo;

import jakarta.validation.constraints.NotNull;

public record CodeCreateRequestVo(@NotNull String code, @NotNull String codeName) {
}
