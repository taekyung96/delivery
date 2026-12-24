import type { AttachFile } from "@/types/attachment";

export type NoticeType = "NOTICE" | "EVENT";
export type NoticeAudience = "OWNER" | "CUSTOMER" | "ALL";
export type NoticeStatus = "SCHEDULED" | "ACTIVE" | "ENDED";

/** 운영자 목록의 공지 1건. */
export interface NoticeAdminItem {
    noticeId: number;
    noticeType: NoticeType;
    noticeAudience: NoticeAudience;
    noticeTitle: string;
    startsAt: string;
    endsAt: string;
    important: boolean;
    status: NoticeStatus;
    authorName: string;
}

export interface NoticeCounts {
    total: number;
    active: number;
    scheduled: number;
    ended: number;
}

export interface NoticeSaveRequest {
    noticeType: NoticeType;
    noticeAudience: NoticeAudience;
    noticeTitle: string;
    bodyHtml: string;
    startsAt: string;
    endsAt: string;
    popup: boolean;
    important: boolean;
    /** 수정할 때만. 그사이 다른 운영자가 고쳤으면 NOTICE_CHANGED. */
    version?: number;
}

/** 운영자 편집 화면의 공지. */
export interface NoticeAdminDetail extends Required<NoticeSaveRequest> {
    noticeId: number;
    imageUrl: string | null;
    files: AttachFile[];
}

/** 사장님에게 보여 주는 공지. bodyHtml은 서버가 정화한 값이다. */
export interface OwnerNotice {
    noticeId: number;
    noticeType: NoticeType;
    noticeTitle: string;
    bodyHtml: string;
    startsAt: string;
    important: boolean;
    ended: boolean;
    imageUrl: string | null;
    /** 끝나지 않았고 아직 읽지 않은 공지. */
    unread: boolean;
    files: AttachFile[];
}
