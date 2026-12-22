import type { OwnerStatus } from "@/types/adminOwner";
import { formatFullDateTime } from "@/lib/utils/formatDateTime";
import type { AdminStaff } from "@/types/adminStaff";

export const STAFF_STATUS_LABEL: Record<OwnerStatus, string> = {
    ACTIVE: "이용 중",
    PENDING: "초대함",
    SUSPENDED: "정지",
};

export const otpText = (staff: AdminStaff) =>
    staff.otpConnected ? "연결됨" : "연결 안 됨";

export const lastLoginText = (staff: AdminStaff) =>
    staff.lastLoginAt ? formatFullDateTime(staff.lastLoginAt) : "—";
