/** 치환문자 1개. backend MailVariableResponseVo와 짝을 이룬다. */
export interface MailVariable {
    key: string;
    label: string;
    sample: string;
    subjectAllowed: boolean;
    required: boolean;
}

export interface MailTemplateSummary {
    templateCode: string;
    templateName: string;
    subject: string;
    updatedAt: string;
}

export interface MailTemplateDetail extends MailTemplateSummary {
    bodyHtml: string;
    version: number;
    variables: MailVariable[];
}

/** 저장하지 않은 편집 내용. */
export interface MailDraft {
    subject: string;
    bodyHtml: string;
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
