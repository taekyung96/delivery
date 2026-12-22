package com.delivery.notice.controller;

import com.delivery.auth.jwt.AuthUser;
import com.delivery.file.vo.DownloadFileVo;
import com.delivery.global.response.ApiResponse;
import com.delivery.global.response.FileDownload;
import com.delivery.global.response.PageResponseVo;
import com.delivery.notice.service.NoticeService;
import com.delivery.notice.vo.NoticeOwnerResponseVo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 사장님 공지·이벤트 API. 조회와 읽음 표시. */
@RestController
@RequestMapping("/api/owner/notices")
@RequiredArgsConstructor
public class NoticeOwnerApiController {

    private final NoticeService noticeService;

    @GetMapping
    public ApiResponse<PageResponseVo<NoticeOwnerResponseVo, Void>> list(@AuthenticationPrincipal AuthUser owner,
            @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(noticeService.listForOwner(owner.userId(), page));
    }

    @GetMapping("/popups")
    public ApiResponse<List<NoticeOwnerResponseVo>> popups(@AuthenticationPrincipal AuthUser owner) {
        return ApiResponse.success(noticeService.popupsForOwner(owner.userId()));
    }

    @GetMapping("/unread-count")
    public ApiResponse<Long> unreadCount(@AuthenticationPrincipal AuthUser owner) {
        return ApiResponse.success(noticeService.unreadCount(owner.userId()));
    }

    @PutMapping("/{noticeId}/read")
    public ApiResponse<Void> markRead(@AuthenticationPrincipal AuthUser owner, @PathVariable Long noticeId) {
        noticeService.markRead(owner.userId(), noticeId);
        return ApiResponse.success(null);
    }

    @PutMapping("/read-all")
    public ApiResponse<Void> markAllRead(@AuthenticationPrincipal AuthUser owner) {
        noticeService.markAllRead(owner.userId());
        return ApiResponse.success(null);
    }

    @GetMapping("/{noticeId}/files/{attachFileId}")
    public ResponseEntity<byte[]> downloadFile(@PathVariable Long noticeId, @PathVariable Long attachFileId) {
        DownloadFileVo file = noticeService.downloadFileForOwner(noticeId, attachFileId);
        return FileDownload.of(file.fileName(), file.contentType(), file.content());
    }
}
