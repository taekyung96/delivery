package com.delivery.adminrole.security;

import com.delivery.adminrole.service.AdminRoleService;
import com.delivery.adminrole.vo.AdminAccess;
import com.delivery.auth.jwt.AuthUser;
import com.delivery.auth.vo.LoginClientInfo;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.ipaccess.service.IpAccessService;
import com.delivery.user.entity.UserRole;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.lang.reflect.AnnotatedElement;
import java.util.Arrays;

/**
 * 운영자 API의 접속 IP(ADR 0045)와 메뉴 권한(ADR 0037)을 요청마다 DB에서 읽어 검사한다. 표시가 없는 `/api/admin` API는 거절한다.
 * 주소 원문이 아니라 Spring이 고른 매핑 패턴으로 판단한다.
 */
@Component
@RequiredArgsConstructor
public class AdminMenuInterceptor implements HandlerInterceptor {

    private final AdminRoleService adminRoleService;
    private final IpAccessService ipAccessService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) {
            return true;
        }
        // 메서드의 표시가 클래스의 표시보다 먼저다
        AnnotatedElement marked = isMarked(method.getMethod()) ? method.getMethod() : method.getBeanType();
        RequireMenu require = AnnotatedElementUtils.findMergedAnnotation(marked, RequireMenu.class);
        String pattern = String.valueOf(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
        if (!isMarked(marked) && !pattern.startsWith("/api/admin")) {
            return true;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthUser user)
                || user.userRole() != UserRole.ADMIN || !isMarked(marked)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        ipAccessService.requireAllowed(LoginClientInfo.from(request).clientIp());
        AdminAccess access = adminRoleService.findAccess(user.userId())
                .orElseThrow(() -> new BusinessException(ErrorCode.FORBIDDEN));
        if (require != null && (require.masterOnly() && !access.master()
                || Arrays.stream(require.value()).noneMatch(access::canUse))) {
            throw new BusinessException(ErrorCode.MENU_FORBIDDEN);
        }
        request.setAttribute(AdminAccess.ATTRIBUTE, access);
        return true;
    }

    private static boolean isMarked(AnnotatedElement element) {
        return AnnotatedElementUtils.hasAnnotation(element, RequireMenu.class)
                || AnnotatedElementUtils.hasAnnotation(element, AnyAdmin.class);
    }
}
