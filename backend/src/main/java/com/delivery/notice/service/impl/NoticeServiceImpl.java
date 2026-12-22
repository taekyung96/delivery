package com.delivery.notice.service.impl;

import com.delivery.adminrole.vo.AdminScope;
import com.delivery.audit.entity.AuditAction;
import com.delivery.audit.service.AdminAuditService;
import com.delivery.file.service.FileService;
import com.delivery.file.vo.AttachFileVo;
import com.delivery.file.vo.CheckedFileVo;
import com.delivery.file.vo.DownloadFileVo;
import com.delivery.global.config.ClockConfig;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.response.PageResponseVo;
import com.delivery.global.util.FileUrls;
import com.delivery.notice.entity.NoticeAudience;
import com.delivery.notice.entity.NoticeEntity;
import com.delivery.notice.entity.NoticeStatus;
import com.delivery.notice.mapper.NoticeMapper;
import com.delivery.notice.repository.NoticeRepository;
import com.delivery.notice.service.NoticeService;
import com.delivery.notice.vo.NoticeAdminDetailResponseVo;
import com.delivery.notice.vo.NoticeAdminItemResponseVo;
import com.delivery.notice.vo.NoticeCountsVo;
import com.delivery.notice.vo.NoticeOwnerResponseVo;
import com.delivery.notice.vo.NoticeSaveRequestVo;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 공지·이벤트 구현.
 */
@Service
@RequiredArgsConstructor
public class NoticeServiceImpl implements NoticeService {

    private static final String IMAGE_PURPOSE = "notice";
    private static final String ATTACH_PURPOSE = "notice-file";
    private static final int ATTACH_MAX_COUNT = 5;
    private static final int POPUP_MAX_COUNT = 5;
    private static final List<NoticeAudience> OWNER_AUDIENCES = List.of(NoticeAudience.OWNER, NoticeAudience.ALL);

    private final NoticeRepository noticeRepository;
    private final NoticeMapper noticeMapper;
    private final FileService fileService;
    private final NoticeAttachGroupLinker attachGroupLinker;
    private final AdminAuditService adminAuditService;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public PageResponseVo<NoticeAdminItemResponseVo, NoticeCountsVo> list(AdminScope scope, String status, int page) {
        NoticeStatus filter = parseStatus(status);
        OffsetDateTime now = OffsetDateTime.now(clock);
        NoticeCountsVo counts = noticeMapper.countByStatus(now);
        long totalCount = filter == null ? counts.total() : switch (filter) {
            case ACTIVE -> counts.active();
            case SCHEDULED -> counts.scheduled();
            case ENDED -> counts.ended();
        };
        int safePage = Math.max(page, 0);
        List<NoticeAdminItemResponseVo> items = noticeMapper
                .findNotices(scope, filter, now, (long) safePage * PageResponseVo.PAGE_SIZE, PageResponseVo.PAGE_SIZE)
                .stream()
                .map(row -> new NoticeAdminItemResponseVo(row.noticeId(), row.noticeType(), row.noticeAudience(),
                        row.noticeTitle(), row.startsAt(), row.endsAt(), row.important(),
                        NoticeStatus.of(row.startsAt(), row.endsAt(), now), row.authorName()))
                .toList();
        return PageResponseVo.of(items, safePage, totalCount, counts);
    }

    @Override
    @Transactional(readOnly = true)
    public NoticeAdminDetailResponseVo get(Long noticeId) {
        return toDetail(require(noticeId));
    }

    @Override
    @Transactional
    public NoticeAdminDetailResponseVo create(Long adminUserId, NoticeSaveRequestVo request) {
        NoticeEntity notice = NoticeEntity.writtenBy(adminUserId);
        apply(notice, request);
        noticeRepository.saveAndFlush(notice);
        record(AuditAction.NOTICE_CREATE, notice);
        return toDetail(notice);
    }

    @Override
    @Transactional
    public NoticeAdminDetailResponseVo update(Long noticeId, NoticeSaveRequestVo request) {
        NoticeEntity notice = require(noticeId);
        if (request.version() == null || request.version() != notice.getVersion()) {
            throw new BusinessException(ErrorCode.NOTICE_CHANGED);
        }
        apply(notice, request);
        flush(notice);
        record(AuditAction.NOTICE_UPDATE, notice);
        return toDetail(notice);
    }

    @Override
    @Transactional
    public void delete(Long noticeId) {
        NoticeEntity notice = require(noticeId);
        notice.delete();
        flush(notice);
        record(AuditAction.NOTICE_DELETE, notice);
    }

    @Override
    public NoticeAdminDetailResponseVo changeImage(Long noticeId, MultipartFile file) {
        // 메뉴 사진과 같이 이미지 검증·저장(FileService)은 DB 트랜잭션 밖에서 한다
        Long oldGroupId = require(noticeId).getImageAttachFileGroupId();
        Long groupId = fileService.replaceImage(oldGroupId, IMAGE_PURPOSE, file);
        NoticeEntity notice = require(noticeId);
        if (oldGroupId == null) {
            notice.linkImageGroup(groupId);
            flush(notice);
        }
        return toDetail(notice);
    }

    @Override
    @Transactional
    public NoticeAdminDetailResponseVo removeImage(Long noticeId) {
        NoticeEntity notice = require(noticeId);
        notice.unlinkImage();
        return toDetail(notice);
    }

    @Override
    public Long addFile(Long noticeId, MultipartFile file) {
        require(noticeId);
        // 받을 수 없는 파일로는 묶음을 만들지 않는다
        CheckedFileVo checked = fileService.checkAttachment(file);
        Long groupId = attachGroupLinker.ensureGroup(noticeId);
        return fileService.addAttachment(groupId, ATTACH_PURPOSE, checked, ATTACH_MAX_COUNT,
                () -> record(AuditAction.NOTICE_FILE_ADD, require(noticeId)));
    }

    @Override
    @Transactional
    public NoticeAdminDetailResponseVo removeFile(Long noticeId, Long attachFileId) {
        NoticeEntity notice = require(noticeId);
        fileService.removeAttachment(notice.getAttachFileGroupId(), attachFileId);
        record(AuditAction.NOTICE_FILE_REMOVE, notice);
        return toDetail(notice);
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadFileVo downloadFile(Long noticeId, Long attachFileId) {
        return attachment(require(noticeId), attachFileId);
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadFileVo downloadFileForOwner(Long noticeId, Long attachFileId) {
        return attachment(requireVisible(noticeId), attachFileId);
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return noticeRepository.countUnread(userId, OWNER_AUDIENCES, OffsetDateTime.now(clock));
    }

    @Override
    @Transactional
    public void markRead(Long userId, Long noticeId) {
        requireVisible(noticeId);
        noticeRepository.markRead(List.of(noticeId), userId);
    }

    @Override
    @Transactional
    public void markAllRead(Long userId) {
        List<Long> unread = noticeRepository.findUnreadIds(userId, OWNER_AUDIENCES, OffsetDateTime.now(clock));
        if (!unread.isEmpty()) {
            noticeRepository.markRead(unread, userId);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseVo<NoticeOwnerResponseVo, Void> listForOwner(Long userId, int page) {
        int safePage = Math.max(page, 0);
        OffsetDateTime now = OffsetDateTime.now(clock);
        Page<NoticeEntity> found = noticeRepository.findStarted(OWNER_AUDIENCES, now,
                PageRequest.of(safePage, PageResponseVo.PAGE_SIZE));
        return PageResponseVo.of(toOwnerResponses(found.getContent(), userId, now), safePage,
                found.getTotalElements(), null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NoticeOwnerResponseVo> popupsForOwner(Long userId) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        // shortcut: 숨김은 브라우저가 걸러서 앞선 5개를 모두 숨기면 6번째는 모달에 안 뜬다, 문제가 되면 숨긴 ID를 받아 거른다
        return toOwnerResponses(noticeRepository.findPopups(OWNER_AUDIENCES, now, Limit.of(POPUP_MAX_COUNT)),
                userId, now);
    }

    private NoticeEntity require(Long noticeId) {
        return noticeRepository.findByNoticeIdAndUseTrue(noticeId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTICE_NOT_FOUND));
    }

    private NoticeEntity requireVisible(Long noticeId) {
        return noticeRepository.findVisible(noticeId, OWNER_AUDIENCES, OffsetDateTime.now(clock))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTICE_NOT_FOUND));
    }

    private DownloadFileVo attachment(NoticeEntity notice, Long attachFileId) {
        return fileService.loadAttachment(notice.getAttachFileGroupId(), attachFileId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private void apply(NoticeEntity notice, NoticeSaveRequestVo request) {
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "끝은 시작보다 뒤여야 해요");
        }
        notice.edit(request.noticeType(), request.noticeAudience(), request.noticeTitle().trim(),
                NoticeHtmlSanitizer.sanitize(request.bodyHtml()), request.startsAt(), request.endsAt(),
                request.popup(), request.important());
    }

    private void flush(NoticeEntity notice) {
        try {
            noticeRepository.saveAndFlush(notice);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new BusinessException(ErrorCode.NOTICE_CHANGED);
        }
    }

    /** 작업 기록: 대상은 제목, 내용은 "받는 사람 · 시작일 ~ 끝일"(서울 날짜). */
    private void record(AuditAction action, NoticeEntity notice) {
        adminAuditService.record(action, notice.getNoticeTitle(), notice.getNoticeAudience().getLabel()
                + " · " + serviceDate(notice.getStartsAt()) + " ~ " + serviceDate(notice.getEndsAt()));
    }

    private static LocalDate serviceDate(OffsetDateTime time) {
        return time.atZoneSameInstant(ClockConfig.SERVICE_ZONE).toLocalDate();
    }

    private NoticeAdminDetailResponseVo toDetail(NoticeEntity notice) {
        Long fileId = fileService.findActiveFileId(notice.getImageAttachFileGroupId()).orElse(null);
        return new NoticeAdminDetailResponseVo(notice.getNoticeId(), notice.getNoticeType(),
                notice.getNoticeAudience(), notice.getNoticeTitle(), notice.getBodyHtml(), notice.getStartsAt(),
                notice.getEndsAt(), notice.isPopup(), notice.isImportant(), FileUrls.of(fileId), notice.getVersion(),
                filesOf(attachmentsOf(List.of(notice)), notice));
    }

    private static List<AttachFileVo> filesOf(Map<Long, List<AttachFileVo>> files, NoticeEntity notice) {
        // Map.of()는 null 키 조회를 거부해 묶음이 없는 공지를 먼저 거른다
        return notice.getAttachFileGroupId() == null
                ? List.of()
                : files.getOrDefault(notice.getAttachFileGroupId(), List.of());
    }

    /** 첨부 묶음 ID → 파일 목록. 여러 공지를 한 번에 읽는다. */
    private Map<Long, List<AttachFileVo>> attachmentsOf(List<NoticeEntity> notices) {
        return fileService.findAttachments(notices.stream()
                .map(NoticeEntity::getAttachFileGroupId)
                .filter(Objects::nonNull)
                .toList());
    }

    /** 사진 ID·첨부파일·읽음은 목록 전체를 한 번에 찾는다. */
    private List<NoticeOwnerResponseVo> toOwnerResponses(List<NoticeEntity> notices, Long userId,
            OffsetDateTime now) {
        Map<Long, List<AttachFileVo>> files = attachmentsOf(notices);
        Set<Long> unread = notices.isEmpty() ? Set.of() : new HashSet<>(noticeRepository.findUnreadIdsIn(
                notices.stream().map(NoticeEntity::getNoticeId).toList(), userId, OWNER_AUDIENCES, now));
        Map<Long, Long> fileIds = fileService.findActiveFileIds(notices.stream()
                .map(NoticeEntity::getImageAttachFileGroupId)
                .filter(Objects::nonNull)
                .toList());
        return notices.stream()
                .map(notice -> new NoticeOwnerResponseVo(notice.getNoticeId(), notice.getNoticeType(),
                        notice.getNoticeTitle(), notice.getBodyHtml(), notice.getStartsAt(), notice.isImportant(),
                        notice.statusAt(now) == NoticeStatus.ENDED,
                        notice.getImageAttachFileGroupId() == null
                                ? null
                                : FileUrls.of(fileIds.get(notice.getImageAttachFileGroupId())),
                        unread.contains(notice.getNoticeId()),
                        filesOf(files, notice)))
                .toList();
    }

    private static NoticeStatus parseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        return Arrays.stream(NoticeStatus.values())
                .filter(value -> value.name().equals(status))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT, "상태 값이 올바르지 않아요"));
    }
}
