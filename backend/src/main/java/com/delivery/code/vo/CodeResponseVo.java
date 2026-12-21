package com.delivery.code.vo;

import com.delivery.code.entity.CodeEntity;

/**
 * 코드 조회 응답 1건.
 */
public record CodeResponseVo(String code, String codeName) {

    public static CodeResponseVo from(CodeEntity entity) {
        return new CodeResponseVo(entity.getCode(), entity.getCodeName());
    }
}
