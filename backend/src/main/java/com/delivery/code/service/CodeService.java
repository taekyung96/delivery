package com.delivery.code.service;

import com.delivery.code.vo.CodeResponseVo;

import java.util.List;

/**
 * 표시용 코드 조회.
 */
public interface CodeService {

    /** 그룹의 코드 목록(사용 안 함 포함)을 표시 순서대로 돌려준다. 그룹이 없거나 코드가 없으면 빈 목록. */
    List<CodeResponseVo> findCodes(String groupCode);

    /** 그룹 안에 사용 중인 코드인지 확인한다. 다른 도메인의 입력값 검증(가게 분류 등)에 쓴다. */
    boolean isActiveCode(String groupCode, String code);
}
