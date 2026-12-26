package com.delivery.global.idempotency;

import com.delivery.global.crypto.EncryptConverter;
import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.type.YesNoConverter;

import java.util.Objects;

/**
 * 처리한 멱등 키 1건 (ADR 0021). 처음엔 처리 중으로 넣고, 성공하면 응답을 담아 완료로 바꾼다.
 */
@Entity
@Table(name = "tb_idempotency_key")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdempotencyKeyEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idempotency_key_id")
    private Long idempotencyKeyId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "idempotency_key", nullable = false, length = 64)
    private String idempotencyKey;

    @Column(name = "request_method", nullable = false, length = 10)
    private String requestMethod;

    @Column(name = "request_path", nullable = false, length = 200)
    private String requestPath;

    /** 요청 내용의 SHA-256. 파일 업로드 요청이면 null. */
    @Column(name = "request_hash", length = 64)
    private String requestHash;

    @Column(name = "response_status")
    private Integer responseStatus;

    /** 배송지 같은 개인정보가 들어 있을 수 있어 암호화한다. */
    @Convert(converter = EncryptConverter.class)
    @Column(name = "response_body_enc")
    private String responseBody;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "completed_yn", nullable = false)
    private boolean completed;

    private IdempotencyKeyEntity(Long userId, String idempotencyKey, String requestMethod, String requestPath,
            String requestHash) {
        this.userId = userId;
        this.idempotencyKey = idempotencyKey;
        this.requestMethod = requestMethod;
        this.requestPath = requestPath;
        this.requestHash = requestHash;
    }

    /** 처리 중 상태로 키를 선점한다. */
    public static IdempotencyKeyEntity claim(Long userId, String idempotencyKey, String requestMethod,
            String requestPath, String requestHash) {
        return new IdempotencyKeyEntity(userId, idempotencyKey, requestMethod, requestPath, requestHash);
    }

    /** 성공 응답을 저장하고 완료로 바꾼다. */
    public void complete(int status, String body) {
        this.responseStatus = status;
        this.responseBody = body;
        this.completed = true;
    }

    /** 같은 API(메서드·경로)에 같은 내용으로 쓴 키인지 확인한다. */
    public boolean isSameRequest(String method, String path, String hash) {
        return requestMethod.equals(method) && requestPath.equals(path) && Objects.equals(requestHash, hash);
    }
}
