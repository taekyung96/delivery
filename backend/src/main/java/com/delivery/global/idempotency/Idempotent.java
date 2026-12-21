package com.delivery.global.idempotency;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 고유값이 없는 생성 API에 붙인다. `Idempotency-Key` 헤더가 필수가 되고, 같은 키로 다시 오면
 * 처음 성공 응답을 그대로 돌려준다 (ADR 0021). 수정·삭제처럼 원래 멱등인 API에는 붙이지 않는다.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Idempotent {
}
