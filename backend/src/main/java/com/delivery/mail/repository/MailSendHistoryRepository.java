package com.delivery.mail.repository;

import com.delivery.mail.entity.MailSendHistoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 메일 발송 이력 저장.
 */
public interface MailSendHistoryRepository extends JpaRepository<MailSendHistoryEntity, Long> {
}
