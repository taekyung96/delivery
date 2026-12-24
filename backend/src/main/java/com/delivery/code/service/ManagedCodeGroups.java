package com.delivery.code.service;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 운영자가 관리하는 코드 묶음 — 화면에서 고르는 이름 목록만 (ADR 0036). 화면에 보이는 순서다.
 */
@Component
public class ManagedCodeGroups {

    public List<String> all() {
        return List.of("STORE_CATEGORY", "REJECT_REASON", "CANCEL_REASON");
    }
}
