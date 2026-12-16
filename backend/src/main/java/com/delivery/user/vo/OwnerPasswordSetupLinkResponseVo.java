package com.delivery.user.vo;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 사장님 등록·비밀번호 설정 링크 재발송 응답.
 *
 * @param setupUrl 메일 발송에 실패했고 local 프로파일일 때만 채운다 (D5). 그 외에는 응답에서 생략한다
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OwnerPasswordSetupLinkResponseVo(Long userId, String userName, boolean mailSent, String setupUrl) {
}
