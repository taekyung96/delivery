package com.delivery.order.vo;

/**
 * 주문 목록의 메뉴 요약 문구. 예: "양념치킨", "양념치킨 2개", "후라이드치킨 외 1개".
 */
public final class OrderMenuSummary {

    private OrderMenuSummary() {
    }

    /**
     * @param firstMenuName 첫 줄의 메뉴 이름
     * @param firstQuantity 첫 줄의 수량
     * @param lineCount     주문 메뉴의 줄 수
     */
    public static String of(String firstMenuName, int firstQuantity, int lineCount) {
        if (lineCount == 0) {
            return "—";
        }
        if (lineCount > 1) {
            return firstMenuName + " 외 " + (lineCount - 1) + "개";
        }
        return firstQuantity > 1 ? firstMenuName + " " + firstQuantity + "개" : firstMenuName;
    }
}
