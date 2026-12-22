package com.delivery.adminrole.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 이 API를 쓸 수 있는 메뉴. 여러 개면 하나만 있어도 된다. */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireMenu {

    AdminMenu[] value();

    /** 마스터만 쓸 수 있는지. */
    boolean masterOnly() default false;
}
