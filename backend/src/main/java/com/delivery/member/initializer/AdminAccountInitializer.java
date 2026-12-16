package com.delivery.member.initializer;

import com.delivery.global.exception.BusinessException;
import com.delivery.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/**
 * 앱 시작 시 운영자 계정이 없으면 만든다. 운영자는 회원가입으로 만들지 않는다 (ADR 0004).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminAccountInitializer implements ApplicationRunner {

    private static final int MIN_PASSWORD_LENGTH = 8;

    private final AdminAccountProperties adminAccountProperties;
    private final MemberService memberService;

    @Override
    public void run(ApplicationArguments args) {
        if (!adminAccountProperties.isConfigured()) {
            log.warn("ADMIN_EMAIL·ADMIN_PASSWORD가 없어 운영자 계정을 만들지 않았어요");
            return;
        }
        if (adminAccountProperties.password().length() < MIN_PASSWORD_LENGTH) {
            log.warn("ADMIN_PASSWORD는 8자 이상이어야 해요");
            return;
        }
        try {
            memberService.createAdminIfAbsent(adminAccountProperties.email(), adminAccountProperties.password());
        } catch (DataIntegrityViolationException e) {
            // 여러 WAS가 동시에 시작하면 먼저 만든 인스턴스가 있을 수 있다 — 정상 상황으로 본다
            log.info("운영자 계정이 이미 있어요");
        } catch (BusinessException e) {
            // 비밀번호 규칙 위반으로 앱 시작까지 막지 않는다
            log.warn("운영자 계정을 만들지 않았어요: {}", e.getMessage());
        }
    }
}
