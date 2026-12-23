package com.delivery.global.idempotency;

import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * 본문을 미리 읽은 뒤에도 컨트롤러가 다시 읽을 수 있는 요청. {@link #readBody()}를 부르기 전에는 원래 요청 그대로다.
 */
class RepeatableBodyRequest extends HttpServletRequestWrapper {

    /** 보관할 수 있는 본문 크기. */
    static final int MAX_BODY_BYTES = 1024 * 1024;

    private byte[] body;

    RepeatableBodyRequest(HttpServletRequest request) {
        super(request);
    }

    /** 본문을 읽어 보관한다. 1MB를 넘으면 INVALID_INPUT. */
    byte[] readBody() throws IOException {
        if (body == null) {
            byte[] read = super.getInputStream().readNBytes(MAX_BODY_BYTES + 1);
            if (read.length > MAX_BODY_BYTES) {
                throw new BusinessException(ErrorCode.INVALID_INPUT, "내용이 너무 길어요");
            }
            body = read;
        }
        return body;
    }

    @Override
    public ServletInputStream getInputStream() throws IOException {
        return body == null ? super.getInputStream() : new BodyInputStream(body);
    }

    @Override
    public BufferedReader getReader() throws IOException {
        if (body == null) {
            return super.getReader();
        }
        Charset charset = getCharacterEncoding() == null
                ? StandardCharsets.UTF_8
                : Charset.forName(getCharacterEncoding());
        return new BufferedReader(new InputStreamReader(getInputStream(), charset));
    }

    /** 보관한 본문을 처음부터 읽는 스트림. */
    private static final class BodyInputStream extends ServletInputStream {

        private final ByteArrayInputStream source;

        private BodyInputStream(byte[] body) {
            this.source = new ByteArrayInputStream(body);
        }

        @Override
        public int read() {
            return source.read();
        }

        @Override
        public int read(byte[] buffer, int offset, int length) {
            return source.read(buffer, offset, length);
        }

        @Override
        public boolean isFinished() {
            return source.available() == 0;
        }

        @Override
        public boolean isReady() {
            return true;
        }

        @Override
        public void setReadListener(ReadListener listener) {
            throw new UnsupportedOperationException();
        }
    }
}
