import type { NoticeAudience, NoticeStatus, NoticeType } from "@/types/notice";

export const NOTICE_TYPE_LABEL: Record<NoticeType, string> = {
    NOTICE: "공지",
    EVENT: "이벤트",
};

export const NOTICE_AUDIENCE_LABEL: Record<NoticeAudience, string> = {
    OWNER: "사장님",
    CUSTOMER: "손님",
    ALL: "모두",
};

export const NOTICE_STATUS_LABEL: Record<NoticeStatus, string> = {
    ACTIVE: "게시 중",
    SCHEDULED: "예정",
    ENDED: "종료",
};
