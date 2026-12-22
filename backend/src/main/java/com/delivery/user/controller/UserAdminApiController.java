package com.delivery.user.controller;

import com.delivery.audit.service.AdminAuditService;
import com.delivery.audit.entity.AuditAction;
import com.delivery.auth.jwt.AuthUser;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.service.LoginHistoryService;
import com.delivery.auth.vo.LoginAttemptVo;
import com.delivery.auth.vo.PasswordSetupTokenVo;
import com.delivery.global.config.ClockConfig;
import com.delivery.global.idempotency.Idempotent;
import com.delivery.global.config.FrontendProperties;
import com.delivery.global.response.ApiResponse;
import com.delivery.global.util.MaskingUtils;
import com.delivery.mail.AppMailProperties;
import com.delivery.mail.service.MailService;
import com.delivery.store.service.StoreService;
import com.delivery.store.vo.StoreDetailResponseVo;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.OwnerContactVo;
import com.delivery.user.vo.OwnerDetailResponseVo;
import com.delivery.user.vo.OwnerDetailVo;
import com.delivery.user.vo.OwnerListResponseVo;
import com.delivery.user.vo.OwnerLoginAttemptResponseVo;
import com.delivery.user.vo.OwnerPasswordSetupLinkResponseVo;
import com.delivery.user.vo.OwnerRegisterRequestVo;
import com.delivery.user.vo.OwnerRegisterResponseVo;
import com.delivery.user.vo.OwnerStoreSummaryVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 운영자의 회원 관리 API. 사장님 계정은 회원가입이 아니라 운영자가 등록한다 (ADR 0016).
 * 사장님 계정 정지·정지 해제(A1), 비밀번호 설정 링크 발급·재발송(D4·S6)도 여기서 다룬다 — 세 도메인
 * (user·auth·mail)을 엮는 orchestrate 호출이라 컨트롤러에서 여러 Service를 함께 부른다(각자 자기 트랜잭션에서 실행).
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class UserAdminApiController {

    /** 메일 본문의 {expiresAt} 표기 (S6, Asia/Seoul). */
    private static final DateTimeFormatter EXPIRES_AT_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ClockConfig.SERVICE_ZONE);
    private static final String OWNER_PASSWORD_SETUP_TEMPLATE_CODE = "OWNER_PASSWORD_SETUP";
    private static final String PASSWORD_SETUP_PATH = "/owner/password/setup?token=";
    /** 상세 화면에 보여줄 최근 로그인 기록 건수. */
    private static final int RECENT_LOGIN_LIMIT = 10;

    private final UserService userService;
    private final AuthService authService;
    private final MailService mailService;
    private final StoreService storeService;
    private final LoginHistoryService loginHistoryService;
    private final FrontendProperties frontendProperties;
    private final AppMailProperties appMailProperties;
    private final AdminAuditService adminAuditService;
    private final Clock clock;

    /** 사장님 목록. status 없으면 전체, q에 '@'가 있으면 이메일 정확 검색, 아니면 이름 부분 검색 (D1·D2·D6). */
    @GetMapping("/owners")
    public ApiResponse<OwnerListResponseVo> listOwners(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(userService.listOwners(status, q, page));
    }

    /** 사장님 상세. 가게·최근 로그인 기록을 함께 담는다. 사장님이 아니거나 없으면 NOT_FOUND. */
    @GetMapping("/owners/{userId}")
    public ApiResponse<OwnerDetailResponseVo> getOwnerDetail(@PathVariable Long userId) {
        OwnerDetailVo owner = userService.findOwnerDetail(userId);
        OwnerStoreSummaryVo store = storeService.findMyStore(userId).map(this::toStoreSummary).orElse(null);
        List<OwnerLoginAttemptResponseVo> recentLogins = loginHistoryService
                .findRecent(userId, RECENT_LOGIN_LIMIT).stream()
                .map(this::toLoginAttemptResponse)
                .toList();
        return ApiResponse.success(new OwnerDetailResponseVo(owner.userId(), owner.userName(), owner.userEmail(),
                owner.ownerStatus(), owner.createdAt(), owner.passwordChangedAt(), owner.lastLoginAt(), store,
                recentLogins));
    }

    private OwnerStoreSummaryVo toStoreSummary(StoreDetailResponseVo store) {
        return new OwnerStoreSummaryVo(store.storeName(), store.categoryCodes(), store.open(),
                store.minOrderAmount(), store.deliveryFee());
    }

    private OwnerLoginAttemptResponseVo toLoginAttemptResponse(LoginAttemptVo attempt) {
        return new OwnerLoginAttemptResponseVo(attempt.loginAt(), attempt.success(), attempt.failureReason(),
                MaskingUtils.maskIp(attempt.clientIp()));
    }

    /** 사장님 계정을 비밀번호 없이 만들고 설정 링크를 메일로 보낸다 (D4·S6). */
    @Idempotent
    @PostMapping("/owners")
    public ApiResponse<OwnerPasswordSetupLinkResponseVo> registerOwner(
            @Valid @RequestBody OwnerRegisterRequestVo request) {
        OwnerRegisterResponseVo owner = userService.registerOwner(request);
        return ApiResponse.success(
                issueAndSendSetupLink(owner.userId(), owner.userName(), request.email().trim(), () -> { }));
    }

    /**
     * 비밀번호 설정 링크를 다시 보낸다(사장님용 "비밀번호를 잊으셨나요?" 대체, D4). 이전 링크는 무효화된다.
     * 대상이 사장님이 아니면 FORBIDDEN, 없으면 NOT_FOUND, 정지된 계정이면 ACCOUNT_SUSPENDED.
     */
    @Idempotent
    @PostMapping("/owners/{userId}/password-setup-link")
    public ApiResponse<OwnerPasswordSetupLinkResponseVo> reissuePasswordSetupLink(@PathVariable Long userId) {
        OwnerContactVo owner = userService.requireActiveOwnerContact(userId);
        // 링크를 발급한 직후 기록한다(메일 발송 실패는 발송 이력에 남는다)
        return ApiResponse.success(issueAndSendSetupLink(owner.userId(), owner.userName(), owner.userEmail(),
                () -> adminAuditService.record(AuditAction.OWNER_SETUP_LINK_RESEND, owner.userName() + " 사장님",
                        "비밀번호 설정 메일")));
    }

    /** 사장님 계정을 정지한다. 즉시 로그인·기존 세션을 모두 끊는다 (A1·A2). */
    @PostMapping("/users/{userId}/suspend")
    public ApiResponse<Void> suspend(@PathVariable Long userId, @AuthenticationPrincipal AuthUser admin) {
        userService.suspend(admin.userId(), userId, OffsetDateTime.now(clock));
        authService.revokeAllTokens(userId);
        return ApiResponse.success(null);
    }

    /** 사장님 계정 정지를 해제한다. */
    @PostMapping("/users/{userId}/activate")
    public ApiResponse<Void> activate(@PathVariable Long userId) {
        userService.activate(userId);
        return ApiResponse.success(null);
    }

    /**
     * 비밀번호 설정 링크 토큰을 발급하고 메일을 보낸다. 메일을 못 보냈고(D5) local 프로파일이면
     * (app.mail.expose-setup-url-when-unsent=true) 응답에 링크를 담는다.
     */
    private OwnerPasswordSetupLinkResponseVo issueAndSendSetupLink(Long userId, String userName, String email,
            Runnable afterIssued) {
        PasswordSetupTokenVo tokenVo = authService.issuePasswordSetupToken(userId);
        afterIssued.run();
        String setupUrl = frontendProperties.frontendBaseUrl() + PASSWORD_SETUP_PATH + tokenVo.rawToken();
        String expiresAtText = EXPIRES_AT_FORMATTER.format(tokenVo.expiresAt());
        boolean mailSent = mailService.send(OWNER_PASSWORD_SETUP_TEMPLATE_CODE, userId, email,
                Map.of("userName", userName, "setupUrl", setupUrl, "expiresAt", expiresAtText));
        boolean exposeUrl = !mailSent && appMailProperties.exposeSetupUrlWhenUnsent();
        return new OwnerPasswordSetupLinkResponseVo(userId, userName, mailSent, exposeUrl ? setupUrl : null);
    }
}
