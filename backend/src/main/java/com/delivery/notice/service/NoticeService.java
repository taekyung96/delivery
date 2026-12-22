package com.delivery.notice.service;

import com.delivery.file.vo.DownloadFileVo;
import com.delivery.global.response.PageResponseVo;
import com.delivery.adminrole.vo.AdminScope;
import com.delivery.notice.vo.NoticeAdminDetailResponseVo;
import com.delivery.notice.vo.NoticeAdminItemResponseVo;
import com.delivery.notice.vo.NoticeCountsVo;
import com.delivery.notice.vo.NoticeOwnerResponseVo;
import com.delivery.notice.vo.NoticeSaveRequestVo;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 공지·이벤트 (ADR 0032). 등록·수정·삭제는 작업 기록에 남는다.
 */
public interface NoticeService {

    PageResponseVo<NoticeAdminItemResponseVo, NoticeCountsVo> list(AdminScope scope, String status, int page);

    NoticeAdminDetailResponseVo get(Long noticeId);

    NoticeAdminDetailResponseVo create(Long adminUserId, NoticeSaveRequestVo request);

    /** request의 version이 지금 값과 다르면 NOTICE_CHANGED. */
    NoticeAdminDetailResponseVo update(Long noticeId, NoticeSaveRequestVo request);

    void delete(Long noticeId);

    NoticeAdminDetailResponseVo changeImage(Long noticeId, MultipartFile file);

    NoticeAdminDetailResponseVo removeImage(Long noticeId);

    /**
     * 첨부파일 1개를 더한다. 5개까지.
     *
     * @return 새 파일 ID
     */
    Long addFile(Long noticeId, MultipartFile file);

    NoticeAdminDetailResponseVo removeFile(Long noticeId, Long attachFileId);

    DownloadFileVo downloadFile(Long noticeId, Long attachFileId);

    /** 사장님이 볼 수 있는 공지의 파일만. 아니면 NOTICE_NOT_FOUND. */
    DownloadFileVo downloadFileForOwner(Long noticeId, Long attachFileId);

    /** 사장님 목록: 시작한 공지 전부(모달 꺼짐·종료 포함). */
    PageResponseVo<NoticeOwnerResponseVo, Void> listForOwner(Long userId, int page);

    /** 사장님 홈 모달: 게시 중이고 모달이 켜진 공지 5개까지. */
    List<NoticeOwnerResponseVo> popupsForOwner(Long userId);

    /** 안 읽은 공지 수. */
    long unreadCount(Long userId);

    /** 사장님이 볼 수 있는 공지를 읽음으로 남긴다. 여러 번 불러도 같다. */
    void markRead(Long userId, Long noticeId);

    void markAllRead(Long userId);
}
