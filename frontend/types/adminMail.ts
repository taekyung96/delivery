/** 치환문자 1개. backend MailVariableResponseVo와 짝을 이룬다. */
export interface MailVariable {
    key: string;
    label: string;
    sample: string;
    subjectAllowed: boolean;
    required: boolean;
    defaultValue: string | null;
}

/** 운영자가 더한 치환문자(저장 요청). */
export type MailVariableInput = Pick<
    MailVariable,
    "key" | "label" | "sample" | "required" | "defaultValue"
>;

export type MailTemplateType = "SYSTEM" | "CAMPAIGN";

export interface MailTemplateSummary {
    templateCode: string;
    templateName: string;
    subject: string;
    updatedAt: string;
    type: MailTemplateType;
    variableLabels: string[];
}

export interface MailTemplateDetail extends Omit<
    MailTemplateSummary,
    "variableLabels"
> {
    bodyHtml: string;
    version: number;
    variables: MailVariable[];
    nextVariableNo: number;
}

/** 저장하지 않은 편집 내용. */
export interface MailDraft {
    subject: string;
    bodyHtml: string;
}

/** 템플릿 저장·미리보기 요청. 이름·치환문자는 캠페인용만 보낸다. */
export interface MailTemplateDraft extends MailDraft {
    templateName?: string;
    variables?: MailVariableInput[];
}

export interface MailPreview {
    fromName: string;
    subject: string;
    html: string;
    summary: string;
}

export type MailSendResult = "SUCCESS" | "FAIL";

export interface MailHistoryItem {
    historyId: number;
    sentAt: string;
    templateName: string;
    campaignName: string | null;
    userName: string;
    maskedEmail: string;
    success: boolean;
    failureReason: string | null;
    test: boolean;
}

export interface MailHistoryListResult {
    items: MailHistoryItem[];
    page: number;
    totalPages: number;
    totalCount: number;
    counts: { all: number; success: number; fail: number };
}

export type CampaignStatus = "DRAFT" | "SENDING" | "DONE";
export type RecipientSource = "OWNER" | "UPLOAD";
export type OwnerFilter = "ALL" | "ACTIVE" | "PENDING";
export type RecipientStatus =
    "READY" | "EXCLUDED" | "SENDING" | "SENT" | "FAILED";

export interface MailCampaignRow {
    campaignId: number;
    campaignName: string;
    status: CampaignStatus;
    recipientSource: RecipientSource | null;
    ownerFilter: OwnerFilter | null;
    totalCount: number;
    sentCount: number;
    failedCount: number;
    startedAt: string | null;
}

export interface MailCampaignListResult {
    items: MailCampaignRow[];
    page: number;
    totalPages: number;
    totalCount: number;
    counts: { all: number; draft: number; sending: number; done: number };
}

export interface MailCampaignDetail {
    campaignId: number;
    campaignName: string;
    templateCode: string;
    templateName: string;
    status: CampaignStatus;
    version: number;
    subject: string;
    bodyHtml: string;
    variables: MailVariable[];
    recipientSource: RecipientSource | null;
    ownerFilter: OwnerFilter | null;
    commonValues: Record<string, string>;
    uploadFileName: string | null;
    uploadedCount: number;
    readyCount: number;
    excludedCount: number;
    sentCount: number;
    failedCount: number;
    waitingCount: number;
    resendableCount: number;
    startedAt: string | null;
}

export interface MailCampaignUpdate extends MailDraft {
    campaignName: string;
    templateCode: string;
    recipientSource: RecipientSource | null;
    ownerFilter: OwnerFilter | null;
    commonValues: Record<string, string>;
    version: number;
}

export interface MailRecipient {
    recipientId: number;
    rowNo: number;
    name: string;
    email: string;
    values: Record<string, string>;
    status: RecipientStatus;
    excludeReason: string | null;
    excludeLabel: string | null;
    excludeVariableKey: string | null;
    failureReason: string | null;
    sentAt: string | null;
}

export interface MailRecipientListResult {
    items: MailRecipient[];
    page: number;
    totalPages: number;
    totalCount: number;
    counts: {
        all: number;
        excluded: number;
        ready: number;
        sent: number;
        failed: number;
    };
}
