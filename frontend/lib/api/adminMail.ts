import { apiFetch } from "@/lib/api/client";
import type {
    MailDraft,
    MailHistoryListResult,
    MailPreview,
    MailSendResult,
    MailTemplateDetail,
    MailTemplateSummary,
} from "@/types/adminMail";

const TEMPLATES_PATH = "/api/admin/mail/templates";

function templatePath(templateCode: string): string {
    return `${TEMPLATES_PATH}/${encodeURIComponent(templateCode)}`;
}

export function fetchMailTemplates(): Promise<MailTemplateSummary[]> {
    return apiFetch<MailTemplateSummary[]>(TEMPLATES_PATH);
}

export function fetchMailTemplate(
    templateCode: string,
): Promise<MailTemplateDetail> {
    return apiFetch<MailTemplateDetail>(templatePath(templateCode));
}

/** 저장한다. 다른 운영자가 먼저 고쳤으면 ApiError(MAIL_TEMPLATE_CHANGED). */
export function saveMailTemplate(
    templateCode: string,
    request: MailDraft & { version: number },
): Promise<MailTemplateDetail> {
    return apiFetch<MailTemplateDetail>(templatePath(templateCode), {
        method: "PUT",
        body: JSON.stringify(request),
    });
}

export function previewMail(
    templateCode: string,
    request: MailDraft & { values: Record<string, string> },
): Promise<MailPreview> {
    return apiFetch<MailPreview>(`${templatePath(templateCode)}/preview`, {
        method: "POST",
        body: JSON.stringify(request),
    });
}

/** 로그인한 운영자 본인에게 테스트 메일을 보낸다. */
export function testSendMail(
    templateCode: string,
    request: MailDraft & { values: Record<string, string> },
): Promise<{ sent: boolean }> {
    return apiFetch<{ sent: boolean }>(
        `${templatePath(templateCode)}/test-send`,
        { method: "POST", body: JSON.stringify(request) },
    );
}

export function fetchMailHistories(params: {
    result?: MailSendResult;
    q?: string;
    days?: number;
    page?: number;
}): Promise<MailHistoryListResult> {
    const search = new URLSearchParams();
    if (params.result) {
        search.set("result", params.result);
    }
    if (params.q) {
        search.set("q", params.q);
    }
    if (params.days) {
        search.set("days", String(params.days));
    }
    search.set("page", String(params.page ?? 0));
    return apiFetch<MailHistoryListResult>(
        `/api/admin/mail/histories?${search.toString()}`,
    );
}
