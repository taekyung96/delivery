package com.delivery.global.exception;

import com.delivery.global.response.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 업로드 용량 제한 예외가 413(FILE_TOO_LARGE)으로 바뀌는지 확인한다 (D5).
 * 실제 서블릿 멀티파트 파싱은 MockMvc 테스트 환경에서 재현하기 어려워, 매핑 로직만 단위로 검증한다
 * (설정값 spring.servlet.multipart.max-file-size: 10MB는 application.yml 참고).
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleMaxUploadSizeExceeded_returns413WithFileTooLargeCode() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleMaxUploadSizeExceeded(
                new MaxUploadSizeExceededException(5 * 1024 * 1024L));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
        assertThat(response.getBody().error().code()).isEqualTo("FILE_TOO_LARGE");
    }
}
