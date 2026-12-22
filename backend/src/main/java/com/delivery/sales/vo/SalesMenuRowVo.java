package com.delivery.sales.vo;

/** 메뉴 하나의 판매 수량과 금액(배달팁 제외). */
public record SalesMenuRowVo(long menuId, String menuName, long quantity, long amount) {
}
