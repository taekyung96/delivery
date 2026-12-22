package com.delivery.mail.service.impl;

import com.delivery.mail.service.MailCampaignDispatcher;
import com.delivery.mail.service.MailService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

/** 트랜잭션을 걸지 않는다 — 메일 서버 호출이 DB 연결을 붙잡지 않게 한다. */
@Service
@RequiredArgsConstructor
public class MailCampaignDispatcherImpl implements MailCampaignDispatcher {

    private static final int BATCH_SIZE = 20;
    private static final Duration BATCH_TIME = Duration.ofSeconds(60);

    private final MailCampaignDispatchSteps steps;
    private final MailService mailService;

    @Override
    public void dispatch() {
        steps.failStale();
        long deadline = System.nanoTime() + BATCH_TIME.toNanos();
        for (int i = 0; i < BATCH_SIZE && System.nanoTime() < deadline; i++) {
            Optional<MailCampaignDispatchSteps.Outgoing> next = steps.claim();
            if (next.isEmpty()) {
                break;
            }
            MailCampaignDispatchSteps.Outgoing mail = next.get();
            steps.finish(mail.recipientId(),
                    mailService.transmit(mail.email(), mail.subject(), mail.html(), mail.text()));
        }
        steps.completeFinished();
    }
}
