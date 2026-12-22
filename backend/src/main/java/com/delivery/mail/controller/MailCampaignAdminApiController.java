package com.delivery.mail.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.global.idempotency.Idempotent;
import com.delivery.global.response.ApiResponse;
import com.delivery.global.response.FileDownload;
import com.delivery.mail.service.MailCampaignService;
import com.delivery.mail.vo.MailCampaignCreateRequestVo;
import com.delivery.mail.vo.MailCampaignDetailResponseVo;
import com.delivery.mail.vo.MailCampaignListResponseVo;
import com.delivery.mail.vo.MailCampaignPreviewRequestVo;
import com.delivery.mail.vo.MailCampaignSendRequestVo;
import com.delivery.mail.vo.MailCampaignUpdateRequestVo;
import com.delivery.mail.vo.MailPreviewResponseVo;
import com.delivery.mail.vo.MailRecipientListResponseVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

import java.io.IOException;

/** 운영자의 메일 캠페인 API (ADMIN 전용). */
@RequireMenu(AdminMenu.MAIL)
@RestController
@RequestMapping("/api/admin/mail/campaigns")
@RequiredArgsConstructor
public class MailCampaignAdminApiController {

    private static final long MAX_RECIPIENT_FILE_BYTES = 5L * 1024 * 1024;

    private final MailCampaignService mailCampaignService;

    @GetMapping
    public ApiResponse<MailCampaignListResponseVo> list(@RequestParam(required = false) String status,
                                                         @RequestParam(required = false) String q,
                                                         @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(mailCampaignService.list(status, q, page));
    }

    @Idempotent
    @PostMapping
    public ApiResponse<MailCampaignDetailResponseVo> create(
            @Valid @RequestBody MailCampaignCreateRequestVo request, @AuthenticationPrincipal AuthUser admin) {
        return ApiResponse.success(mailCampaignService.create(request, admin.userId()));
    }

    @GetMapping("/{id}")
    public ApiResponse<MailCampaignDetailResponseVo> get(@PathVariable Long id) {
        return ApiResponse.success(mailCampaignService.get(id));
    }

    @PutMapping("/{id}")
    public ApiResponse<MailCampaignDetailResponseVo> update(
            @PathVariable Long id, @Valid @RequestBody MailCampaignUpdateRequestVo request) {
        return ApiResponse.success(mailCampaignService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        mailCampaignService.delete(id);
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/preview")
    public ApiResponse<MailPreviewResponseVo> preview(
            @PathVariable Long id, @Valid @RequestBody MailCampaignPreviewRequestVo request) {
        return ApiResponse.success(mailCampaignService.preview(id, request));
    }

    @PostMapping("/{id}/recipients")
    public ApiResponse<MailCampaignDetailResponseVo> upload(@PathVariable Long id,
                                                             @RequestParam("file") MultipartFile file)
            throws IOException {
        String fileName = file.getOriginalFilename();
        if (file.isEmpty() || fileName == null || fileName.length() > 200) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "파일을 골라 주세요");
        }
        if (file.getSize() > MAX_RECIPIENT_FILE_BYTES) {
            throw new BusinessException(ErrorCode.FILE_TOO_LARGE, "5MB 이하 파일만 올릴 수 있어요");
        }
        return ApiResponse.success(mailCampaignService.upload(id, fileName, file.getBytes()));
    }

    @GetMapping("/{id}/recipients")
    public ApiResponse<MailRecipientListResponseVo> recipients(@PathVariable Long id,
                                                                @RequestParam(required = false) String status,
                                                                @RequestParam(required = false) String q,
                                                                @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(mailCampaignService.recipients(id, status, q, page));
    }

    @GetMapping("/{id}/recipients/excluded-file")
    public ResponseEntity<byte[]> excludedFile(@PathVariable Long id) {
        return FileDownload.excel("확인 필요한 명단.xlsx", mailCampaignService.excludedFile(id));
    }

    @Idempotent
    @PostMapping("/{id}/send")
    public ApiResponse<MailCampaignDetailResponseVo> send(
            @PathVariable Long id, @Valid @RequestBody MailCampaignSendRequestVo request) {
        return ApiResponse.success(mailCampaignService.send(id, request));
    }

    @Idempotent
    @PostMapping("/{id}/resend-failed")
    public ApiResponse<MailCampaignDetailResponseVo> resendFailed(@PathVariable Long id) {
        return ApiResponse.success(mailCampaignService.resendFailed(id));
    }
}
