package com.delivery.mail.repository;

import com.delivery.mail.entity.CampaignStatus;
import com.delivery.mail.entity.MailCampaignEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MailCampaignRepository extends JpaRepository<MailCampaignEntity, Long> {

    /** 상태를 바꾸기 전에 행을 잠근다 — 보내기·삭제·수정이 겹쳐도 하나씩 처리된다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM MailCampaignEntity c WHERE c.mailCampaignId = :id")
    Optional<MailCampaignEntity> findForUpdate(Long id);

    /** 잠그기 전에 엔티티를 읽어 두면 버전 충돌이 나므로 ID만 가져온다. */
    @Query("SELECT c.mailCampaignId FROM MailCampaignEntity c WHERE c.status = :status")
    List<Long> findIdsByStatus(CampaignStatus status);

    /** 하루 한도 검사를 한 번에 하나씩 하도록 트랜잭션 잠금을 잡는다. */
    @Query(value = "SELECT CAST(pg_advisory_xact_lock(hashtext('mail-daily-limit')) AS text)", nativeQuery = true)
    String lockDailyLimit();
}
