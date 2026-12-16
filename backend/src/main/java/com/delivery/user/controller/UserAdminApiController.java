package com.delivery.user.controller;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.auth.service.AuthService;
import com.delivery.auth.vo.PasswordSetupTokenVo;
import com.delivery.global.config.FrontendProperties;
import com.delivery.global.response.ApiResponse;
import com.delivery.mail.AppMailProperties;
import com.delivery.mail.service.MailService;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.OwnerContactVo;
import com.delivery.user.vo.OwnerPasswordSetupLinkResponseVo;
import com.delivery.user.vo.OwnerRegisterRequestVo;
import com.delivery.user.vo.OwnerRegisterResponseVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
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
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.of("Asia/Seoul"));
    private static final String OWNER_PASSWORD_SETUP_TEMPLATE_CODE = "OWNER_PASSWORD_SETUP";
    private static final String PASSWORD_SETUP_PATH = "/owner/password/setup?token=";

    private final UserService userService;
    private final AuthService authService;
    private final MailService mailService;
    private final FrontendProperties frontendProperties;
    private final AppMailProperties appMailProperties;
    private final Clock clock;

    /** 사장님 계정을 비밀번호 없이 만들고 설정 링크를 메일로 보낸다 (D4·S6). */
    @PostMapping("/owners")
    public ApiResponse<OwnerPasswordSetupLinkResponseVo> registerOwner(
            @Valid @RequestBody OwnerRegisterRequestVo request) {
        OwnerRegisterResponseVo owner = userService.registerOwner(request);
        return ApiResponse.success(issueAndSendSetupLink(owner.userId(), owner.userName(), request.email().trim()));
    }

    /**
     * 비밀번호 설정 링크를 다시 보낸다(사장님용 "비밀번호를 잊으셨나요?" 대체, D4). 이전 링크는 무효화된다.
     * 대상이 사장님이 아니면 FORBIDDEN, 없으면 NOT_FOUND, 정지된 계정이면 ACCOUNT_SUSPENDED.
     */
    @PostMapping("/owners/{userId}/password-setup-link")
    public ApiResponse<OwnerPasswordSetupLinkResponseVo> reissuePasswordSetupLink(@PathVariable Long userId) {
        OwnerContactVo owner = userService.requireActiveOwnerContact(userId);
        return ApiResponse.success(issueAndSendSetupLink(owner.userId(), owner.userName(), owner.userEmail()));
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
    private OwnerPasswordSetupLinkResponseVo issueAndSendSetupLink(Long userId, String userName, String email) {
        PasswordSetupTokenVo tokenVo = authService.issuePasswordSetupToken(userId);
        String setupUrl = frontendProperties.frontendBaseUrl() + PASSWORD_SETUP_PATH + tokenVo.rawToken();
        String expiresAtText = EXPIRES_AT_FORMATTER.format(tokenVo.expiresAt());
        boolean mailSent = mailService.send(OWNER_PASSWORD_SETUP_TEMPLATE_CODE, userId, email,
                Map.of("userName", userName, "setupUrl", setupUrl, "expiresAt", expiresAtText));
        boolean exposeUrl = !mailSent && appMailProperties.exposeSetupUrlWhenUnsent();
        return new OwnerPasswordSetupLinkResponseVo(userId, userName, mailSent, exposeUrl ? setupUrl : null);
    }
}
