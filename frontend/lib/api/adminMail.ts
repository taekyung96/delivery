import { apiBlob, apiFetch } from "@/lib/api/client";
import type {
    CampaignStatus,
    MailCampaignDetail,
    MailCampaignListResult,
    MailCampaignUpdate,
    MailDraft,
    MailHistoryListResult,
    MailPreview,
    MailRecipientListResult,
    MailSendResult,
    MailTemplateDetail,
    MailTemplateDraft,
    MailTemplateSummary,
    RecipientStatus,
} from "@/types/adminMail";

const TEMPLATES_PATH = "/api/admin/mail/templates";
const CAMPAIGNS_PATH = "/api/admin/mail/campaigns";

/** templateCode가 null이면 저장 전 새 템플릿 경로. */
function templatePath(templateCode: string | null): string {
    return templateCode
        ? `${TEMPLATES_PATH}/${encodeURIComponent(templateCode)}`
        : TEMPLATES_PATH;
}

function campaignPath(campaignId: number): string {
    return `${CAMPAIGNS_PATH}/${campaignId}`;
}

/** 값이 있는 조건만 담은 query string. */
function query(params: Record<string, string | number | undefined>): string {
    const search = new URLSearchParams();
    for (const [key, value] of Object.entries(params)) {
        if (value !== undefined && value !== "") {
            search.set(key, String(value));
        }
    }
    return search.toString();
}

function post<T>(path: string, body?: unknown): Promise<T> {
    return apiFetch<T>(path, {
        method: "POST",
        body: body === undefined ? undefined : JSON.stringify(body),
    });
}

export function fetchMailTemplates(): Promise<MailTemplateSummary[]> {
    return apiFetch<MailTemplateSummary[]>(TEMPLATES_PATH);
}

export function fetchMailTemplate(
    templateCode: string,
): Promise<MailTemplateDetail> {
    return apiFetch<MailTemplateDetail>(templatePath(templateCode));
}

export function createMailTemplate(
    request: MailTemplateDraft,
): Promise<MailTemplateDetail> {
    return post<MailTemplateDetail>(TEMPLATES_PATH, request);
}

/** 저장한다. 다른 운영자가 먼저 고쳤으면 ApiError(MAIL_TEMPLATE_CHANGED). */
export function saveMailTemplate(
    templateCode: string,
    request: MailTemplateDraft & { version: number },
): Promise<MailTemplateDetail> {
    return apiFetch<MailTemplateDetail>(templatePath(templateCode), {
        method: "PUT",
        body: JSON.stringify(request),
    });
}

export function deleteMailTemplate(templateCode: string): Promise<void> {
    return apiFetch<void>(templatePath(templateCode), { method: "DELETE" });
}

export function downloadRecipientForm(templateCode: string): Promise<Blob> {
    return apiBlob(`${templatePath(templateCode)}/recipient-form`);
}

export function previewMail(
    templateCode: string | null,
    request: MailTemplateDraft & { values: Record<string, string> },
): Promise<MailPreview> {
    return post<MailPreview>(`${templatePath(templateCode)}/preview`, request);
}

/** 로그인한 운영자 본인에게 테스트 메일을 보낸다. */
export function testSendMail(
    templateCode: string | null,
    request: MailTemplateDraft & { values: Record<string, string> },
): Promise<{ sent: boolean }> {
    return post<{ sent: boolean }>(
        `${templatePath(templateCode)}/test-send`,
        request,
    );
}

export function fetchMailHistories(params: {
    result?: MailSendResult;
    q?: string;
    from?: string;
    to?: string;
    page?: number;
}): Promise<MailHistoryListResult> {
    return apiFetch<MailHistoryListResult>(
        `/api/admin/mail/histories?${query({ ...params, page: params.page ?? 0 })}`,
    );
}

export function fetchCampaigns(params: {
    status?: CampaignStatus;
    q?: string;
    page: number;
}): Promise<MailCampaignListResult> {
    return apiFetch<MailCampaignListResult>(
        `${CAMPAIGNS_PATH}?${query(params)}`,
    );
}

export function createCampaign(request: {
    campaignName: string;
    templateCode: string;
}): Promise<MailCampaignDetail> {
    return post<MailCampaignDetail>(CAMPAIGNS_PATH, request);
}

export function fetchCampaign(campaignId: number): Promise<MailCampaignDetail> {
    return apiFetch<MailCampaignDetail>(campaignPath(campaignId));
}

export function saveCampaign(
    campaignId: number,
    request: MailCampaignUpdate,
): Promise<MailCampaignDetail> {
    return apiFetch<MailCampaignDetail>(campaignPath(campaignId), {
        method: "PUT",
        body: JSON.stringify(request),
    });
}

export function deleteCampaign(campaignId: number): Promise<void> {
    return apiFetch<void>(campaignPath(campaignId), { method: "DELETE" });
}

export function previewCampaign(
    campaignId: number,
    request: Partial<MailDraft> & { commonValues?: Record<string, string> },
): Promise<MailPreview> {
    return post<MailPreview>(`${campaignPath(campaignId)}/preview`, request);
}

export function uploadRecipients(
    campaignId: number,
    file: File,
): Promise<MailCampaignDetail> {
    const body = new FormData();
    body.append("file", file);
    return apiFetch<MailCampaignDetail>(
        `${campaignPath(campaignId)}/recipients`,
        { method: "POST", body },
    );
}

export function fetchRecipients(
    campaignId: number,
    params: { status?: RecipientStatus; q?: string; page: number },
): Promise<MailRecipientListResult> {
    return apiFetch<MailRecipientListResult>(
        `${campaignPath(campaignId)}/recipients?${query(params)}`,
    );
}

export function downloadExcludedRecipients(campaignId: number): Promise<Blob> {
    return apiBlob(`${campaignPath(campaignId)}/recipients/excluded-file`);
}

export function sendCampaign(
    campaignId: number,
    request: { version: number; recipientCount: number },
): Promise<MailCampaignDetail> {
    return post<MailCampaignDetail>(
        `${campaignPath(campaignId)}/send`,
        request,
    );
}

export function resendFailedRecipients(
    campaignId: number,
): Promise<MailCampaignDetail> {
    return post<MailCampaignDetail>(
        `${campaignPath(campaignId)}/resend-failed`,
    );
}
