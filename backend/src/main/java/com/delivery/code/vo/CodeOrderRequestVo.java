package com.delivery.code.vo;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/** 묶음의 전체 코드를 새 순서대로 담는다. */
public record CodeOrderRequestVo(@NotNull List<String> codes) {
}
