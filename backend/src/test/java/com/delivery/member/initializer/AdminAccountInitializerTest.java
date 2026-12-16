package com.delivery.member.initializer;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.member.service.MemberService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationArguments;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * 여러 WAS가 동시에 시작할 때의 경쟁 상황, 짧은·너무 긴 비밀번호 방어를 확인한다.
 */
class AdminAccountInitializerTest {

    private final MemberService memberService = mock(MemberService.class);
    private final ApplicationArguments args = mock(ApplicationArguments.class);

    @Test
    void run_raceWithAnotherInstance_doesNotFail() {
        AdminAccountProperties properties = new AdminAccountProperties("admin@test.com", "adminpass123");
        doThrow(new DataIntegrityViolationException("member_email_hash_uk"))
                .when(memberService).createAdminIfAbsent(anyString(), anyString());

        AdminAccountInitializer initializer = new AdminAccountInitializer(properties, memberService);

        assertThatCode(() -> initializer.run(args)).doesNotThrowAnyException();
    }

    @Test
    void run_shortPassword_skipsCreation() {
        AdminAccountProperties properties = new AdminAccountProperties("admin@test.com", "short1");

        new AdminAccountInitializer(properties, memberService).run(args);

        verify(memberService, never()).createAdminIfAbsent(anyString(), anyString());
    }

    @Test
    void run_passwordRejectedByService_doesNotFailStartup() {
        AdminAccountProperties properties = new AdminAccountProperties("admin@test.com", "가".repeat(25));
        doThrow(new BusinessException(ErrorCode.INVALID_INPUT))
                .when(memberService).createAdminIfAbsent(anyString(), anyString());

        AdminAccountInitializer initializer = new AdminAccountInitializer(properties, memberService);

        assertThatCode(() -> initializer.run(args)).doesNotThrowAnyException();
    }
}
