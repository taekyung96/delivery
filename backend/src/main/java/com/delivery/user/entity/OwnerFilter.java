package com.delivery.user.entity;

/** 메일을 보낼 사장님 범위. 정지 계정은 어느 범위에도 넣지 않는다. */
public enum OwnerFilter {
    ALL, ACTIVE, PENDING
}
