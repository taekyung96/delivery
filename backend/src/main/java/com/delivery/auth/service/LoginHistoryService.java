package com.delivery.auth.service;

import com.delivery.auth.entity.LoginType;
import com.delivery.auth.vo.LoginClientInfo;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * 로그인 시도 이력 기록·조회. 기록 메서드는 로그인 처리가 그 뒤에 실패하거나 외부 트랜잭션이 롤백돼도
 * 항상 커밋돼야 한다(별도 트랜잭션).
 */
public interface LoginHistoryService {

    /** 이메일 로그인 잠금 계산(D1)에 쓸 최근 시도 목록(오래된 순, 최대 10건). */
    List<LoginLockCalculator.Attempt> findRecentEmailAttempts(String userEmailHash);

    /** 로그인 성공 이력을 남긴다. */
    void recordSuccess(Long userId, String userEmailHash, LoginType loginType, LoginClientInfo clientInfo,
                        OffsetDateTime at);

    /**
     * 로그인 실패 이력을 남긴다.
     *
     * @param failureReason BAD_CREDENTIALS | LOCKED | SOCIAL_ERROR
     */
    void recordFailure(Long userId, String userEmailHash, LoginType loginType, String failureReason,
                        LoginClientInfo clientInfo, OffsetDateTime at);
}
