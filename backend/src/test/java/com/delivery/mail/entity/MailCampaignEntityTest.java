package com.delivery.mail.entity;

import com.delivery.global.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MailCampaignEntityTest {

    @Test
    void status_allowsOnlyDraftSendingDoneAndReopen() {
        OffsetDateTime now = OffsetDateTime.now();
        MailCampaignEntity campaign = new MailCampaignEntity("a", 1L);
        assertThatThrownBy(() -> campaign.complete(now)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(campaign::reopen).isInstanceOf(BusinessException.class);
        campaign.requireDeletable();

        campaign.startSending(now);
        assertThatThrownBy(() -> campaign.startSending(now)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> campaign.rename("b")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(campaign::requireDeletable).isInstanceOf(BusinessException.class);

        campaign.complete(now);
        campaign.requireDeletable();
        campaign.reopen();
        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.SENDING);
    }
}
