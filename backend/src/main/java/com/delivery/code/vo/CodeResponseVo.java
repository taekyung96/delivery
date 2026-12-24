package com.delivery.code.vo;

import com.delivery.code.entity.CodeEntity;

/**
 * 코드 조회 응답 1건.
 *
 * @param use false면 새로 고를 수 없다. 이미 고른 값의 이름을 보여 줄 때는 그대로 쓴다
 */
public record CodeResponseVo(String code, String codeName, boolean use) {

    public static CodeResponseVo from(CodeEntity entity) {
        return new CodeResponseVo(entity.getCode(), entity.getCodeName(), entity.isUse());
    }
}
