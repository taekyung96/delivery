package com.delivery.notice.service.impl;

import com.delivery.file.service.FileService;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.notice.entity.NoticeEntity;
import com.delivery.notice.repository.NoticeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** 공지의 첨부 묶음을 하나만 만든다. 공지 행을 잠가 동시에 올려도 묶음이 둘 생기지 않는다. */
@Component
@RequiredArgsConstructor
class NoticeAttachGroupLinker {

    private final NoticeRepository noticeRepository;
    private final FileService fileService;

    @Transactional
    public Long ensureGroup(Long noticeId) {
        NoticeEntity notice = noticeRepository.findForUpdate(noticeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTICE_NOT_FOUND));
        if (notice.getAttachFileGroupId() == null) {
            notice.linkAttachGroup(fileService.createPrivateGroup());
        }
        return notice.getAttachFileGroupId();
    }
}
