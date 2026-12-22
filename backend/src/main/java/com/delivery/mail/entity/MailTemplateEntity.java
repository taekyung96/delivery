package com.delivery.mail.entity;

import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.EnumType;
import jakarta.persistence.FetchType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.type.YesNoConverter;

import java.util.ArrayList;
import java.util.List;

/**
 * 메일 템플릿. 자연키(template_code)로 조회한다. 제목·본문은 코드에 두지 않고 이 표에서 읽어 치환한다.
 * 운영자가 제목·본문을 고칠 수 있고, 동시에 고치면 늦은 저장을 거부한다(@Version).
 */
@Entity
@Table(name = "tb_mail_template")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MailTemplateEntity extends BaseTimeEntity {

    @Id
    @Column(name = "template_code", length = 50)
    private String templateCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "template_type", nullable = false, length = 20)
    private TemplateType templateType;

    @Column(name = "last_variable_no", nullable = false)
    private int lastVariableNo;

    // 캠페인용 템플릿마다 20개 이하라 함께 읽는다 (트랜잭션 밖 테스트 발송에서도 쓴다)
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tb_mail_template_variable", joinColumns = @JoinColumn(name = "template_code"))
    @OrderBy("sortOrder")
    private List<MailTemplateVariable> variables = new ArrayList<>();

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

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    /** 제목·본문을 바꾼다. 본문은 정화가 끝난 값만 받는다. */
    public void edit(String subject, String bodyHtml, String bodyText) {
        this.subject = subject;
        this.bodyHtml = bodyHtml;
        this.bodyText = bodyText;
    }

    /** 운영자가 만드는 캠페인용 템플릿. 내용은 {@link #edit}로 채운다. */
    public static MailTemplateEntity campaign(String templateCode) {
        MailTemplateEntity template = new MailTemplateEntity();
        template.templateCode = templateCode;
        template.templateType = TemplateType.CAMPAIGN;
        template.use = true;
        return template;
    }

    /** 캠페인용 템플릿의 이름과 치환문자를 통째로 바꾼다. */
    public void changeDefinition(String templateName, List<MailTemplateVariable> next, int lastVariableNo) {
        this.templateName = templateName;
        this.variables.clear();
        this.variables.addAll(next);
        this.lastVariableNo = lastVariableNo;
    }

    /** 목록에서 숨긴다. 이력·캠페인이 참조하므로 행은 남긴다. */
    public void hide() {
        this.use = false;
    }

    public boolean isUsable() {
        return use;
    }
}
