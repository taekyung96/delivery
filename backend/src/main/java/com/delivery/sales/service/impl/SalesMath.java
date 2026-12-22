package com.delivery.sales.service.impl;

/**
 * 매출 화면에 보내는 비율·평균 계산.
 */
final class SalesMath {

    private SalesMath() {
    }

    /** 주문당 평균(원 단위 반올림). 주문이 없으면 null. */
    static Long average(long amount, long count) {
        return count == 0 ? null : Math.round((double) amount / count);
    }

    /** 앞 값 대비 증감 %(정수 반올림). 어느 한쪽이 없거나 앞 값이 0이면 null. */
    static Integer changeRate(Long current, Long previous) {
        if (current == null || previous == null || previous == 0) {
            return null;
        }
        return (int) Math.round((current - previous) * 100.0 / previous);
    }

    /** 최고 매출 대비 달력 색 단계: 75% 이상 3, 45% 이상 2, 그 밖의 매출 1, 매출 없음 0. */
    static int level(long amount, long max) {
        if (amount <= 0) {
            return 0;
        }
        double ratio = (double) amount / max;
        return ratio >= 0.75 ? 3 : ratio >= 0.45 ? 2 : 1;
    }
}
