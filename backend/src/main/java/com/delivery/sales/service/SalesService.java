package com.delivery.sales.service;

import com.delivery.sales.vo.SalesHomeResponseVo;
import com.delivery.sales.vo.SalesReportResponseVo;
import com.delivery.sales.vo.SalesSettlementResponseVo;

import java.time.LocalDate;

/**
 * 로그인한 사장님 가게의 매출·정산 조회. 가게가 없으면 빈 결과(0원)를 돌려준다.
 */
public interface SalesService {

    SalesHomeResponseVo findHome(Long ownerUserId);

    /** from~to(양 끝 포함) 매출. 둘 다 null이면 최근 7일. 하나만 있거나 from이 to보다 늦거나 31일을 넘으면 INVALID_INPUT. */
    SalesReportResponseVo findReport(Long ownerUserId, LocalDate from, LocalDate to);

    SalesSettlementResponseVo findSettlements(Long ownerUserId);

    /** findReport와 같은 조건의 날짜별(하루면 시간대별) 매출 엑셀. 받은 기록을 남긴다. */
    byte[] downloadReport(Long ownerUserId, LocalDate from, LocalDate to);

    /** 화면에 보이는 정산 내역 엑셀. 받은 기록을 남긴다. */
    byte[] downloadSettlements(Long ownerUserId);
}
