import { formatFullDateTime } from "@/lib/utils/formatDateTime";

/** 마지막 로그인 시각. 로그인한 적이 없으면 "기록 없음". */
export const lastLoginText = (lastLoginAt: string | null) =>
    lastLoginAt ? formatFullDateTime(lastLoginAt) : "기록 없음";
