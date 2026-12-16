package com.delivery.mail.repository;

import com.delivery.mail.entity.MailTemplateEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 메일 템플릿 조회.
 */
public interface MailTemplateRepository extends JpaRepository<MailTemplateEntity, String> {
}
