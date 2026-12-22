package com.delivery.global.idempotency;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * `@Idempotent` API의 멱등 키를 처리한다 (ADR 0021).
 * 처리 전: 키를 선점한다. 이미 완료된 키면 저장된 응답을 그대로 돌려주고 본 처리를 건너뛴다.
 * 처리 후: 성공(2xx)이면 `IdempotencyResponseAdvice`가 담아 둔 본문으로 완료 처리, 아니면 키를 지운다.
 */
@Component
@RequiredArgsConstructor
public class IdempotencyInterceptor implements HandlerInterceptor {

    public static final String HEADER = "Idempotency-Key";
    static final String CLAIMED_ID_ATTRIBUTE = IdempotencyInterceptor.class.getName() + ".claimedId";
    static final String RESPONSE_BODY_ATTRIBUTE = IdempotencyInterceptor.class.getName() + ".responseBody";

    /** UUID 등 — 영문·숫자·하이픈 8~64자. */
    private static final Pattern KEY_PATTERN = Pattern.compile("^[A-Za-z0-9-]{8,64}$");

    private final IdempotencyKeyStore store;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!isIdempotent(handler)) {
            return true;
        }
        String key = request.getHeader(HEADER);
        if (key == null || !KEY_PATTERN.matcher(key).matches()) {
            throw new BusinessException(ErrorCode.IDEMPOTENCY_KEY_REQUIRED);
        }
        Long userId = currentUserId();
        String method = request.getMethod();
        String path = request.getRequestURI();
        try {
            request.setAttribute(CLAIMED_ID_ATTRIBUTE, store.claim(userId, key, method, path));
            return true;
        } catch (DataIntegrityViolationException e) {
            // 같은 회원이 같은 키를 이미 썼다 — 다른 API면 충돌, 처리 중이면 거절, 완료면 처음 응답을 그대로
            IdempotencyKeyEntity existing = store.find(userId, key)
                    .orElseThrow(() -> new BusinessException(ErrorCode.REQUEST_IN_PROGRESS));
            if (!existing.isSameRequest(method, path)) {
                throw new BusinessException(ErrorCode.IDEMPOTENCY_KEY_CONFLICT);
            }
            if (!existing.isCompleted()) {
                throw new BusinessException(ErrorCode.REQUEST_IN_PROGRESS);
            }
            replay(response, existing);
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
            Exception ex) {
        Object claimedId = request.getAttribute(CLAIMED_ID_ATTRIBUTE);
        if (!(claimedId instanceof Long id)) {
            return;
        }
        Object body = request.getAttribute(RESPONSE_BODY_ATTRIBUTE);
        int status = response.getStatus();
        if (ex == null && status >= 200 && status < 300 && body instanceof String json) {
            store.complete(id, status, json);
        } else {
            store.release(id);
        }
    }

    private static boolean isIdempotent(Object handler) {
        return handler instanceof HandlerMethod method && method.hasMethodAnnotation(Idempotent.class);
    }

    private static Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthUser user)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return user.userId();
    }

    private static void replay(HttpServletResponse response, IdempotencyKeyEntity existing) throws Exception {
        response.setStatus(existing.getResponseStatus());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(existing.getResponseBody());
    }
}
