import type { BadgeVariant } from "@/components/common/Badge";
import type { OwnerStatus } from "@/types/adminOwner";

/** 사장님 계정 상태 라벨 (D1). 상태값 라벨 분기는 이 한 곳에만 둔다. */
export const OWNER_STATUS_LABEL: Record<OwnerStatus, string> = {
    ACTIVE: "사용 중",
    PENDING: "비밀번호 설정 전",
    SUSPENDED: "정지",
};

/** 사장님 계정 상태별 배지 색. */
export const OWNER_STATUS_BADGE_VARIANT: Record<OwnerStatus, BadgeVariant> = {
    ACTIVE: "success",
    PENDING: "warning",
    SUSPENDED: "danger",
};
