package com.delivery.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 사장님·운영자 비밀번호 단방향 암호화.
 * SecurityConfig가 간편 로그인 성공 핸들러(→ AuthService → 이 빈)를 생성자로 주입받게 되면서,
 * SecurityConfig 안에 두면 순환 참조가 생겨 별도 설정 클래스로 뺐다.
 */
@Configuration
public class PasswordEncoderConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
