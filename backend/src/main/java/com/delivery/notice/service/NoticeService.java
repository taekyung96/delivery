package com.delivery.notice.service;

import com.delivery.global.response.PageResponseVo;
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

    PageResponseVo<NoticeAdminItemResponseVo, NoticeCountsVo> list(String status, int page);

    NoticeAdminDetailResponseVo get(Long noticeId);

    NoticeAdminDetailResponseVo create(Long adminUserId, NoticeSaveRequestVo request);

    /** request의 version이 지금 값과 다르면 NOTICE_CHANGED. */
    NoticeAdminDetailResponseVo update(Long noticeId, NoticeSaveRequestVo request);

    void delete(Long noticeId);

    NoticeAdminDetailResponseVo changeImage(Long noticeId, MultipartFile file);

    NoticeAdminDetailResponseVo removeImage(Long noticeId);

    /** 사장님 목록: 시작한 공지 전부(모달 꺼짐·종료 포함). */
    PageResponseVo<NoticeOwnerResponseVo, Void> listForOwner(int page);

    /** 사장님 홈 모달: 게시 중이고 모달이 켜진 공지 5개까지. */
    List<NoticeOwnerResponseVo> popupsForOwner();
}
