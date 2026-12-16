package com.delivery.user.initializer;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.user.service.UserService;
import com.delivery.user.vo.OwnerRegisterRequestVo;
import com.delivery.user.vo.OwnerRegisterResponseVo;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationArguments;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 로컬 샘플 사장님 계정 생성, 이미 있을 때(경쟁 포함) 실패하지 않는지 확인한다.
 */
class LocalSampleDataInitializerTest {

    private final UserService userService = mock(UserService.class);
    private final ApplicationArguments args = mock(ApplicationArguments.class);

    @Test
    void run_registersSampleOwner() {
        when(userService.registerOwner(any())).thenReturn(new OwnerRegisterResponseVo(1L, "테스트 사장님"));

        new LocalSampleDataInitializer(userService).run(args);

        verify(userService).registerOwner(
                eq(new OwnerRegisterRequestVo("owner1@test.com", "owner-pass-1", "테스트 사장님")));
    }

    @Test
    void run_alreadyExists_doesNotFail() {
        doThrow(new BusinessException(ErrorCode.DUPLICATE_EMAIL)).when(userService).registerOwner(any());

        assertThatCode(() -> new LocalSampleDataInitializer(userService).run(args)).doesNotThrowAnyException();
    }
}
