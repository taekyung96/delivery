package com.delivery.auth.service;

import com.delivery.auth.vo.PasswordSetupLinkResponseVo;
import com.delivery.auth.vo.PasswordSetupTokenVo;
import com.delivery.global.config.ClockConfig;
import com.delivery.global.config.FrontendProperties;
import com.delivery.mail.AppMailProperties;
import com.delivery.mail.service.MailService;
import com.delivery.user.entity.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * 비밀번호 설정 링크를 발급해 역할에 맞는 메일과 화면 주소로 보낸다 (D4·S6).
 */
@Component
@RequiredArgsConstructor
public class PasswordSetupMailer {

    private static final String OWNER_TEMPLATE_CODE = "OWNER_PASSWORD_SETUP";
    private static final String ADMIN_TEMPLATE_CODE = "ADMIN_PASSWORD_SETUP";
    /** 메일 본문의 {expiresAt} 표기 (S6, Asia/Seoul). */
    private static final DateTimeFormatter EXPIRES_AT_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ClockConfig.SERVICE_ZONE);

    private final AuthService authService;
    private final MailService mailService;
    private final FrontendProperties frontendProperties;
    private final AppMailProperties appMailProperties;

    public static boolean isSetupTemplate(String templateCode) {
        return OWNER_TEMPLATE_CODE.equals(templateCode) || ADMIN_TEMPLATE_CODE.equals(templateCode);
    }

    /** 설정 화면 주소. 뒤에 토큰을 붙인다. */
    public static String setupPath(String templateCode) {
        return (ADMIN_TEMPLATE_CODE.equals(templateCode) ? "/admin" : "/owner") + "/password/setup?token=";
    }

    /**
     * 메일을 못 보냈고(D5) local 프로파일이면(app.mail.expose-setup-url-when-unsent=true) 응답에 링크를 담는다.
     */
    public PasswordSetupLinkResponseVo send(Long userId, String userName, String email, UserRole role) {
        String templateCode = role == UserRole.ADMIN ? ADMIN_TEMPLATE_CODE : OWNER_TEMPLATE_CODE;
        PasswordSetupTokenVo token = authService.issuePasswordSetupToken(userId);
        String setupUrl = frontendProperties.frontendBaseUrl() + setupPath(templateCode) + token.rawToken();
        boolean mailSent = mailService.send(templateCode, userId, email, Map.of("userName", userName,
                "setupUrl", setupUrl, "expiresAt", EXPIRES_AT_FORMATTER.format(token.expiresAt())));
        boolean exposeUrl = !mailSent && appMailProperties.exposeSetupUrlWhenUnsent();
        return new PasswordSetupLinkResponseVo(userId, userName, mailSent, exposeUrl ? setupUrl : null);
    }
}
