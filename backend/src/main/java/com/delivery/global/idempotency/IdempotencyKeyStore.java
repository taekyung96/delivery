package com.delivery.global.idempotency;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * 멱등 키 DB 작업. 각 작업은 API 본 처리와 따로 커밋해야 해서(선점은 처리 전에 보여야 하고,
 * 본 처리가 롤백돼도 정리는 남아야 한다) 모두 별도 트랜잭션(REQUIRES_NEW)으로 돈다.
 */
@Component
@RequiredArgsConstructor
public class IdempotencyKeyStore {

    private final IdempotencyKeyRepository repository;

    /**
     * 처리 중 상태로 키를 넣는다. 같은 (회원, 키)가 이미 있으면 UK 위반 예외가 난다 — 호출하는 쪽이 받아 기존 행을 본다.
     * @return 새 행 ID
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Long claim(Long userId, String key, String method, String path, String hash) {
        return repository.saveAndFlush(IdempotencyKeyEntity.claim(userId, key, method, path, hash))
                .getIdempotencyKeyId();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public Optional<IdempotencyKeyEntity> find(Long userId, String key) {
        return repository.findByUserIdAndIdempotencyKey(userId, key);
    }

    /** 성공 응답을 저장하고 완료로 바꾼다. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void complete(Long id, int status, String body) {
        repository.findById(id).ifPresent(key -> key.complete(status, body));
    }

    /** 실패한 요청의 키를 지워 같은 키로 다시 보낼 수 있게 한다. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void release(Long id) {
        repository.deleteById(id);
    }

    /** 기준 일시보다 오래된 키를 지운다. 처리 중에 서버가 꺼져 남은 키도 지운다. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deleteBefore(OffsetDateTime before) {
        repository.deleteBefore(before);
    }
}
