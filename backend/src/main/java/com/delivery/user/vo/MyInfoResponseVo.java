package com.delivery.user.vo;

import com.delivery.user.entity.SocialProvider;

/**
 * 손님 내 정보 응답.
 *
 * @param provider 가입한 간편 로그인. 연결 정보가 없으면 null
 */
public record MyInfoResponseVo(String userName, SocialProvider provider, int addressCount,
        long reviewCount) {
}
