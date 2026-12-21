package com.delivery.user.initializer;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 로컬 확인용 샘플 사장님 계정을 앱 시작 시 만든다. {@code application-local.yml}에서만 켜고
 * 다른 프로파일은 기본값 {@code false}라 운영 환경에서는 동작하지 않는다 (ADR 0017).
 *
 * <p>이메일은 {@code tb_user.user_email_enc}에 암호화해서 저장해 키가 앱에만 있으므로,
 * Flyway SQL로는 이 데이터를 만들 수 없다 (ADR 0010, 0017).</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.seed.local-sample", name = "enabled", havingValue = "true")
public class LocalSampleDataInitializer implements ApplicationRunner {

    // 로컬 전용 테스트 계정. docs/api/auth.md에 그대로 공개돼 있다
    private static final String SAMPLE_OWNER_EMAIL = "owner1@test.com";
    private static final String SAMPLE_OWNER_PASSWORD = "owner-pass-1";
    private static final String SAMPLE_OWNER_USER_NAME = "테스트 사장님";

    private final UserService userService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            // shortcut: owner-pass-1은 새 비밀번호 정책(S4·A4)을 어길 수 있다 — createOwnerWithPassword는
            // 정책 검사를 건너뛰는 로컬 전용 내부 메서드라 그대로 둔다. 실제 등록(D4)은 메일 설정 링크를 쓴다
            userService.createOwnerWithPassword(SAMPLE_OWNER_EMAIL, SAMPLE_OWNER_PASSWORD, SAMPLE_OWNER_USER_NAME);
            log.info("로컬 샘플 사장님 계정을 만들었어요");
        } catch (BusinessException e) {
            if (e.getErrorCode() == ErrorCode.DUPLICATE_EMAIL) {
                // 이미 만들어져 있거나(재시작), 여러 WAS가 동시에 시작한 경우 — 정상 상황으로 본다
                log.info("로컬 샘플 사장님 계정이 이미 있어요");
                return;
            }
            throw e;
        }
    }
}
