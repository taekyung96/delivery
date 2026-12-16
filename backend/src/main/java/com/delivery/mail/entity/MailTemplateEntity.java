package com.delivery.mail.entity;

import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.type.YesNoConverter;

/**
 * 메일 템플릿. 자연키(template_code)로 조회한다. 제목·본문은 코드에 두지 않고 이 표에서 읽어 치환한다.
 * 운영자가 내용을 수정하는 화면은 5단계 범위라 이번 작업은 조회만 한다.
 */
@Entity
@Table(name = "tb_mail_template")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MailTemplateEntity extends BaseTimeEntity {

    @Id
    @Column(name = "template_code", length = 50)
    private String templateCode;

    @Column(name = "template_name", nullable = false, length = 100)
    private String templateName;

    @Column(name = "subject", nullable = false, length = 200)
    private String subject;

    @Column(name = "body_html", nullable = false)
    private String bodyHtml;

    @Column(name = "body_text", nullable = false)
    private String bodyText;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "use_yn", nullable = false)
    private boolean use;

    public boolean isUsable() {
        return use;
    }
}
