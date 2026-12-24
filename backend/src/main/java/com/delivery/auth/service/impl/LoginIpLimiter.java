package com.delivery.auth.service.impl;

import com.delivery.auth.service.LoginHistoryService;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.OffsetDateTime;

/** 한 IP에서 계정을 바꿔 가며 비밀번호를 대입하는 것을 막는다. 계정별 잠금(LoginLockPolicy)과 따로 센다 (ADR 0046). */
@Component
class LoginIpLimiter {

    /** ErrorCode.LOGIN_TOO_MANY_ATTEMPTS의 안내 문구와 같은 시간이다. */
    private static final Duration WINDOW = Duration.ofMinutes(10);

    private final LoginHistoryService loginHistoryService;
    private final int failureLimit;

    LoginIpLimiter(LoginHistoryService loginHistoryService,
                   @Value("${app.auth.login-ip-failure-limit}") int failureLimit) {
        this.loginHistoryService = loginHistoryService;
        this.failureLimit = failureLimit;
    }

    /** 최근 실패가 한도에 이르렀으면 거절한다. 거절은 이력에 남기지 않아 제한 시간이 늘어나지 않는다. */
    void requireWithinLimit(String clientIp, OffsetDateTime now) {
        if (loginHistoryService.countIpFailuresSince(clientIp, now.minus(WINDOW)) >= failureLimit) {
            throw new BusinessException(ErrorCode.LOGIN_TOO_MANY_ATTEMPTS);
        }
    }
}
