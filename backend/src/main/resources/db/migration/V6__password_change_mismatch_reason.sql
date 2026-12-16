-- V6: 로그인 이력 실패 사유에 PASSWORD_CHANGE_MISMATCH 추가 — 비밀번호 변경 API로 현재 비밀번호를
-- 대입해 로그인 잠금(D1)을 우회하려는 시도를 막기 위해 별도로 센다 (보안 리뷰).
-- V1~V5는 적용·커밋된 파일이라 수정하지 않는다. 컬럼·제약 변경 없이 코멘트만 다시 단다.

COMMENT ON COLUMN tb_user_login_history.failure_reason IS '실패 사유 — BAD_CREDENTIALS(이메일·비밀번호 불일치) | LOCK_STARTED(5번째 실패, 잠금 시작·기준점) | LOCKED(잠금 중 시도) | SOCIAL_ERROR(간편 로그인 오류) | PASSWORD_CHANGE_MISMATCH(로그인 상태에서 비밀번호 변경 API에 현재 비밀번호를 잘못 대입). 성공이면 NULL';
