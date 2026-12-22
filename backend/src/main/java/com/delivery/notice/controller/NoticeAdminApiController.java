package com.delivery.notice.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.adminrole.vo.AdminAccess;
import com.delivery.auth.jwt.AuthUser;
import com.delivery.file.vo.DownloadFileVo;
import com.delivery.global.idempotency.Idempotent;
import com.delivery.global.response.ApiResponse;
import com.delivery.global.response.FileDownload;
import com.delivery.global.response.PageResponseVo;
import com.delivery.notice.service.NoticeService;
import com.delivery.notice.vo.NoticeAdminDetailResponseVo;
import com.delivery.notice.vo.NoticeAdminItemResponseVo;
import com.delivery.notice.vo.NoticeCountsVo;
import com.delivery.notice.vo.NoticeSaveRequestVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 운영자 공지·이벤트 API. */
@RequireMenu(AdminMenu.NOTICE)
@RestController
@RequestMapping("/api/admin/notices")
@RequiredArgsConstructor
public class NoticeAdminApiController {

    private final NoticeService noticeService;

    @GetMapping
    public ApiResponse<PageResponseVo<NoticeAdminItemResponseVo, NoticeCountsVo>> list(
            @RequestAttribute(AdminAccess.ATTRIBUTE) AdminAccess me,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(noticeService.list(me.scope(), status, page));
    }

    @GetMapping("/{noticeId}")
    public ApiResponse<NoticeAdminDetailResponseVo> get(@PathVariable Long noticeId) {
        return ApiResponse.success(noticeService.get(noticeId));
    }

    @Idempotent
    @PostMapping
    public ApiResponse<NoticeAdminDetailResponseVo> create(@AuthenticationPrincipal AuthUser admin,
            @Valid @RequestBody NoticeSaveRequestVo request) {
        return ApiResponse.success(noticeService.create(admin.userId(), request));
    }

    @PutMapping("/{noticeId}")
    public ApiResponse<NoticeAdminDetailResponseVo> update(@PathVariable Long noticeId,
            @Valid @RequestBody NoticeSaveRequestVo request) {
        return ApiResponse.success(noticeService.update(noticeId, request));
    }

    @DeleteMapping("/{noticeId}")
    public ApiResponse<Void> delete(@PathVariable Long noticeId) {
        noticeService.delete(noticeId);
        return ApiResponse.success(null);
    }

    @PutMapping("/{noticeId}/image")
    public ApiResponse<NoticeAdminDetailResponseVo> changeImage(@PathVariable Long noticeId,
            @RequestParam("file") MultipartFile file) {
        return ApiResponse.success(noticeService.changeImage(noticeId, file));
    }

    /** 첨부파일 1개를 더한다. 응답은 저장되는 값이라(멱등 키) 파일 이름 없이 ID만 준다. */
    @Idempotent
    @PostMapping("/{noticeId}/files")
    public ApiResponse<Long> addFile(@PathVariable Long noticeId, @RequestParam("file") MultipartFile file) {
        return ApiResponse.success(noticeService.addFile(noticeId, file));
    }

    @DeleteMapping("/{noticeId}/files/{attachFileId}")
    public ApiResponse<NoticeAdminDetailResponseVo> removeFile(@PathVariable Long noticeId,
            @PathVariable Long attachFileId) {
        return ApiResponse.success(noticeService.removeFile(noticeId, attachFileId));
    }

    @GetMapping("/{noticeId}/files/{attachFileId}")
    public ResponseEntity<byte[]> downloadFile(@PathVariable Long noticeId, @PathVariable Long attachFileId) {
        DownloadFileVo file = noticeService.downloadFile(noticeId, attachFileId);
        return FileDownload.of(file.fileName(), file.contentType(), file.content());
    }

    @DeleteMapping("/{noticeId}/image")
    public ApiResponse<NoticeAdminDetailResponseVo> removeImage(@PathVariable Long noticeId) {
        return ApiResponse.success(noticeService.removeImage(noticeId));
    }
}
