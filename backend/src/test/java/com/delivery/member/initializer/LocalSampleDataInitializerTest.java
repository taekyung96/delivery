package com.delivery.member.initializer;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.member.service.MemberService;
import com.delivery.member.vo.OwnerRegisterRequestVo;
import com.delivery.member.vo.OwnerRegisterResponseVo;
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

    private final MemberService memberService = mock(MemberService.class);
    private final ApplicationArguments args = mock(ApplicationArguments.class);

    @Test
    void run_registersSampleOwner() {
        when(memberService.registerOwner(any())).thenReturn(new OwnerRegisterResponseVo(1L, "테스트 사장님"));

        new LocalSampleDataInitializer(memberService).run(args);

        verify(memberService).registerOwner(
                eq(new OwnerRegisterRequestVo("owner1@test.com", "owner-pass-1", "테스트 사장님")));
    }

    @Test
    void run_alreadyExists_doesNotFail() {
        doThrow(new BusinessException(ErrorCode.DUPLICATE_EMAIL)).when(memberService).registerOwner(any());

        assertThatCode(() -> new LocalSampleDataInitializer(memberService).run(args)).doesNotThrowAnyException();
    }
}
