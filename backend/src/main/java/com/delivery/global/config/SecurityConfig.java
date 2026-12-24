package com.delivery.global.config;

import com.delivery.auth.jwt.JwtAuthenticationFilter;
import com.delivery.auth.jwt.JwtProvider;
import com.delivery.auth.jwt.PasswordChangeRequiredFilter;
import com.delivery.auth.oauth.CookieOAuth2AuthorizationRequestRepository;
import com.delivery.auth.oauth.NoOpOAuth2AuthorizedClientRepository;
import com.delivery.auth.oauth.OAuth2LoginFailureHandler;
import com.delivery.auth.oauth.OAuth2LoginSuccessHandler;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.user.service.UserService;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * 인증·권한 설정. JWT는 쿠키(또는 Authorization 헤더)로 받고, 쿠키 인증이라 CSRF 토큰을 검사한다 (ADR 0006, 0016).
 * 401·403 응답도 GlobalExceptionHandler가 같은 ApiResponse 형태로 만든다.
 */
@Configuration
public class SecurityConfig {

    private final JwtProvider jwtProvider;
    private final UserService userService;
    private final HandlerExceptionResolver handlerExceptionResolver;
    private final CookieOAuth2AuthorizationRequestRepository authorizationRequestRepository;
    private final OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler;
    private final OAuth2LoginFailureHandler oAuth2LoginFailureHandler;

    public SecurityConfig(JwtProvider jwtProvider, UserService userService,
                          @Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver,
                          CookieOAuth2AuthorizationRequestRepository authorizationRequestRepository,
                          OAuth2LoginSuccessHandler oAuth2LoginSuccessHandler,
                          OAuth2LoginFailureHandler oAuth2LoginFailureHandler) {
        this.jwtProvider = jwtProvider;
        this.userService = userService;
        this.handlerExceptionResolver = handlerExceptionResolver;
        this.authorizationRequestRepository = authorizationRequestRepository;
        this.oAuth2LoginSuccessHandler = oAuth2LoginSuccessHandler;
        this.oAuth2LoginFailureHandler = oAuth2LoginFailureHandler;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // XSRF-TOKEN 쿠키 → X-XSRF-TOKEN 헤더 (Spring Security 7 SPA 기본값)
                .csrf(csrf -> csrf.spa())
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint((request, response, e) -> handlerExceptionResolver.resolveException(
                                request, response, null, new BusinessException(ErrorCode.UNAUTHORIZED)))
                        .accessDeniedHandler((request, response, e) -> {
                            // CSRF 검증 실패는 FORBIDDEN과 구분해서 알려준다(권한 문제가 아니라 토큰이 낡은 것)
                            ErrorCode errorCode = e instanceof CsrfException
                                    ? ErrorCode.CSRF_INVALID
                                    : ErrorCode.FORBIDDEN;
                            handlerExceptionResolver.resolveException(request, response, null,
                                    new BusinessException(errorCode));
                        }))
                .authorizeHttpRequests(auth -> auth
                        // 에러 디스패치(/error 재전달)와 비동기 디스패치(SSE 종료)는 인증 검사 없이 통과시킨다.
                        // 비동기 요청의 권한은 처음 요청에서 검사한다
                        .dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.ASYNC).permitAll()
                        .requestMatchers("/api/health").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/refresh", "/api/auth/logout")
                        .permitAll()
                        // 2차 인증은 로그인 전 상태라 비로그인 허용 — 임시 토큰 쿠키를 서비스에서 확인하고 CSRF는 검사한다
                        .requestMatchers(HttpMethod.POST, "/api/auth/otp/**").permitAll()
                        // 비밀번호 설정 링크(S6)는 로그인 전 상태라 둘 다 비로그인 허용 — POST도 CSRF는 그대로 검사한다
                        .requestMatchers(HttpMethod.GET, "/api/auth/password-setup/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/password-setup").permitAll()
                        // 코드값(ADR 0005)·첨부파일 조회(ADR 0008)는 손님 화면에서도 비로그인으로 쓴다
                        .requestMatchers(HttpMethod.GET, "/api/codes/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/files/**").permitAll()
                        // 가게·메뉴 조회와 장바구니 금액 계산은 로그인 전에도 쓴다
                        .requestMatchers(HttpMethod.GET, "/api/stores/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/orders/quote").permitAll()
                        .requestMatchers("/api/orders/**", "/api/payments/**", "/api/my/**").hasRole("CUSTOMER")
                        // 자동 로그아웃의 활동 알림은 운영자만 (ADR 0035)
                        .requestMatchers(HttpMethod.POST, "/api/auth/activity").hasRole("ADMIN")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/owner/**").hasRole("OWNER")
                        .anyRequest().authenticated())
                .addFilterBefore(new JwtAuthenticationFilter(jwtProvider, userService), UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new PasswordChangeRequiredFilter(handlerExceptionResolver), JwtAuthenticationFilter.class)
                .oauth2Login(oauth2 -> oauth2
                        .loginPage("/login") // 백엔드 기본 로그인 페이지 생성을 끈다 (화면은 Next.js /login)
                        .authorizationEndpoint(endpoint -> endpoint
                                .authorizationRequestRepository(authorizationRequestRepository))
                        .authorizedClientRepository(new NoOpOAuth2AuthorizedClientRepository())
                        .successHandler(oAuth2LoginSuccessHandler)
                        .failureHandler(oAuth2LoginFailureHandler));

        return http.build();
    }
}
