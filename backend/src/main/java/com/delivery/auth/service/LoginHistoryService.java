package com.delivery.auth.service;

import com.delivery.adminrole.vo.AdminScope;
import com.delivery.auth.entity.LoginType;
import com.delivery.auth.vo.LoginAttemptVo;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.auth.vo.LoginHistoryCountsVo;
import com.delivery.auth.vo.LoginHistoryItemResponseVo;
import com.delivery.global.response.PageResponseVo;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 로그인 시도 이력 기록·조회.
 */
public interface LoginHistoryService {

    /**
     * 이메일 로그인 잠금 계산(D1)의 기준점 — 이 이메일 해시의 가장 최근 "성공" 또는 "LOCK_STARTED" 행.
     * 둘 다 없으면 빈 값(지금까지 한 번도 성공·잠금이 없었다는 뜻).
     */
    Optional<LoginResetPoint> findResetPoint(String userEmailHash);

    /** 기준점(없으면 전체) 이후의 BAD_CREDENTIALS·OTP_MISMATCH 실패 수. */
    long countBadCredentialsSince(String userEmailHash, Optional<OffsetDateTime> resetPointAt);

    /**
     * userId 기준 특정 실패 사유의 최근(시간 창 내) 건수. 로그인 잠금(D1)과는 별개의 단순 시간 창 계수라
     * 성공·LOCK_STARTED로 리셋되지 않는다 — 비밀번호 변경 API로 현재 비밀번호를 대입하는 시도를 세는 데 쓴다.
     */
    long countFailuresSince(Long userId, String failureReason, OffsetDateTime since);

    /** 이 IP(IPv6는 같은 /64)에서 비밀번호·2차 인증 코드를 틀린 수. 잠긴 계정에 시도한 것도 센다. */
    long countIpFailuresSince(String clientIp, OffsetDateTime since);

    /** 같은 이메일의 실패 처리를 지금 트랜잭션이 끝날 때까지 막는다. */
    void lockAttempts(String userEmailHash);

    /** 로그인 성공 이력을 남긴다. 바깥 트랜잭션이 롤백돼도 남는다. */
    void recordSuccess(Long userId, String userEmailHash, LoginType loginType, LoginClientInfo clientInfo,
                        OffsetDateTime at);

    /**
     * 로그인 실패 이력을 남긴다. 트랜잭션 안에서 부르면 함께 롤백되므로, 남아야 하면 별도 트랜잭션에서 부른다.
     *
     * @param failureReason UserLoginHistoryEntity.FAILURE_REASON_* 상수 중 하나
     */
    void recordFailure(Long userId, String userEmailHash, LoginType loginType, String failureReason,
                        LoginClientInfo clientInfo, OffsetDateTime at);

    /** 기준 일시보다 오래된 이력을 지운다. */
    void deleteBefore(OffsetDateTime before);

    /** userId의 최근 로그인 시도 limit건(최신순) — 운영자 상세 화면(D4). IP는 원문 그대로 준다. */
    List<LoginAttemptVo> findRecent(Long userId, int limit);

    /**
     * 운영자 로그인 이력 목록. 이메일·IP는 가려서 담는다.
     *
     * @param result SUCCESS | FAIL, 전체면 null
     * @param q      '@'가 있으면 이메일 정확 검색, 아니면 이름 부분 검색
     * @param from   한국 날짜. to와 함께 없으면 전체 기간
     * @param to     이 날짜까지(포함)
     */
    PageResponseVo<LoginHistoryItemResponseVo, LoginHistoryCountsVo> listForAdmin(AdminScope scope,
            String result, String q,
            LocalDate from, LocalDate to, int page);

    /**
     * 잠금 계산 기준점 1건.
     *
     * @param lockStarted true면 LOCK_STARTED(잠금이 시작된) 행, false면 성공 행
     * @param at          그 행의 시각
     */
    record LoginResetPoint(boolean lockStarted, OffsetDateTime at) {
    }
}
