package com.delivery.mail.controller;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.adminrole.security.RequireMenu;
import com.delivery.adminrole.vo.AdminAccess;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import com.delivery.auth.jwt.AuthUser;
import com.delivery.global.idempotency.Idempotent;
import com.delivery.global.response.ApiResponse;
import com.delivery.global.response.FileDownload;
import com.delivery.mail.service.MailAdminService;
import com.delivery.mail.vo.MailHistoryListResponseVo;
import com.delivery.mail.vo.MailPreviewRequestVo;
import com.delivery.mail.vo.MailPreviewResponseVo;
import com.delivery.mail.vo.MailTemplateCreateRequestVo;
import com.delivery.mail.vo.MailTemplateDetailResponseVo;
import com.delivery.mail.vo.MailTemplateSummaryResponseVo;
import com.delivery.mail.vo.MailTemplateUpdateRequestVo;
import com.delivery.mail.vo.MailTestSendResponseVo;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDate;
import java.util.List;

/**
 * 운영자의 메일 관리 API (ADMIN 전용).
 */
@RequireMenu(AdminMenu.MAIL)
@RestController
@RequestMapping("/api/admin/mail")
@RequiredArgsConstructor
public class MailAdminApiController {

    private static final String ADMIN_SETUP_TEMPLATE_CODE = "ADMIN_PASSWORD_SETUP";

    private final MailAdminService mailAdminService;

    @GetMapping("/templates")
    public ApiResponse<List<MailTemplateSummaryResponseVo>> listTemplates() {
        return ApiResponse.success(mailAdminService.listTemplates());
    }

    @GetMapping("/templates/{code}")
    public ApiResponse<MailTemplateDetailResponseVo> getTemplate(@PathVariable String code) {
        return ApiResponse.success(mailAdminService.getTemplate(code));
    }

    @Idempotent
    @PostMapping("/templates")
    public ApiResponse<MailTemplateDetailResponseVo> createTemplate(
            @Valid @RequestBody MailTemplateCreateRequestVo request) {
        return ApiResponse.success(mailAdminService.createTemplate(request));
    }

    @DeleteMapping("/templates/{code}")
    public ApiResponse<Void> deleteTemplate(@PathVariable String code) {
        mailAdminService.deleteTemplate(code);
        return ApiResponse.success(null);
    }

    @GetMapping("/templates/{code}/recipient-form")
    public ResponseEntity<byte[]> recipientForm(@PathVariable String code) {
        return FileDownload.excel("명단 양식.xlsx", mailAdminService.recipientForm(code));
    }

    @PostMapping("/templates/preview")
    public ApiResponse<MailPreviewResponseVo> previewNew(@Valid @RequestBody MailPreviewRequestVo request) {
        return ApiResponse.success(mailAdminService.preview(null, request));
    }

    @Idempotent
    @PostMapping("/templates/test-send")
    public ApiResponse<MailTestSendResponseVo> testSendNew(
            @Valid @RequestBody MailPreviewRequestVo request, @AuthenticationPrincipal AuthUser admin) {
        return ApiResponse.success(mailAdminService.testSend(null, request, admin.userId()));
    }

    @PutMapping("/templates/{code}")
    public ApiResponse<MailTemplateDetailResponseVo> updateTemplate(
            @RequestAttribute(AdminAccess.ATTRIBUTE) AdminAccess me,
            @PathVariable String code, @Valid @RequestBody MailTemplateUpdateRequestVo request) {
        // 설정 링크가 담긴 운영자 메일을 바꾸면 더 높은 운영자의 계정을 가로챌 수 있다
        if (ADMIN_SETUP_TEMPLATE_CODE.equals(code) && !me.master()) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "운영자 안내 메일은 마스터만 고칠 수 있어요");
        }
        return ApiResponse.success(mailAdminService.updateTemplate(code, request));
    }

    @PostMapping("/templates/{code}/preview")
    public ApiResponse<MailPreviewResponseVo> preview(
            @PathVariable String code, @Valid @RequestBody MailPreviewRequestVo request) {
        return ApiResponse.success(mailAdminService.preview(code, request));
    }

    /** 로그인한 운영자 본인에게 보낸다. 받는 주소는 요청에서 받지 않는다. */
    @Idempotent
    @PostMapping("/templates/{code}/test-send")
    public ApiResponse<MailTestSendResponseVo> testSend(
            @PathVariable String code, @Valid @RequestBody MailPreviewRequestVo request,
            @AuthenticationPrincipal AuthUser admin) {
        return ApiResponse.success(mailAdminService.testSend(code, request, admin.userId()));
    }

    @GetMapping("/histories")
    public ApiResponse<MailHistoryListResponseVo> listHistories(
            @RequestAttribute(AdminAccess.ATTRIBUTE) AdminAccess me,
            @RequestParam(required = false) String result,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page) {
        return ApiResponse.success(mailAdminService.listHistories(me.scope(), result, q, from, to, page));
    }
}
