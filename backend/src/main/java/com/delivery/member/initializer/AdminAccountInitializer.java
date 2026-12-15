package com.delivery.member.initializer;

import com.delivery.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 앱 시작 시 운영자 계정이 없으면 만든다. 운영자는 회원가입으로 만들지 않는다 (ADR 0004).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminAccountInitializer implements ApplicationRunner {

    private final AdminAccountProperties adminAccountProperties;
    private final MemberService memberService;

    @Override
    public void run(ApplicationArguments args) {
        if (!adminAccountProperties.isConfigured()) {
            log.warn("ADMIN_EMAIL·ADMIN_PASSWORD가 없어 운영자 계정을 만들지 않았어요");
            return;
        }
        memberService.createAdminIfAbsent(adminAccountProperties.email(), adminAccountProperties.password());
    }
}
