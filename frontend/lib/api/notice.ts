import { apiFetch } from "@/lib/api/client";
import { queryString } from "@/lib/api/queryString";
import type { PageResult } from "@/types/adminQuery";
import type {
    NoticeAdminDetail,
    NoticeAdminItem,
    NoticeCounts,
    NoticeSaveRequest,
    NoticeStatus,
    OwnerNotice,
} from "@/types/notice";

export function fetchAdminNotices(params: {
    status?: NoticeStatus;
    page: number;
}): Promise<PageResult<NoticeAdminItem, NoticeCounts>> {
    return apiFetch(`/api/admin/notices?${queryString(params)}`);
}

export function fetchAdminNotice(noticeId: number): Promise<NoticeAdminDetail> {
    return apiFetch(`/api/admin/notices/${noticeId}`);
}

export function createNotice(
    request: NoticeSaveRequest,
): Promise<NoticeAdminDetail> {
    return apiFetch("/api/admin/notices", {
        method: "POST",
        body: JSON.stringify(request),
    });
}

export function updateNotice(
    noticeId: number,
    request: NoticeSaveRequest,
): Promise<NoticeAdminDetail> {
    return apiFetch(`/api/admin/notices/${noticeId}`, {
        method: "PUT",
        body: JSON.stringify(request),
    });
}

export function deleteNotice(noticeId: number): Promise<void> {
    return apiFetch(`/api/admin/notices/${noticeId}`, { method: "DELETE" });
}

/** 사진을 올려 바로 교체한다. 새 공지는 저장해 noticeId가 생긴 뒤에 부른다. */
export function uploadNoticeImage(
    noticeId: number,
    file: File,
): Promise<NoticeAdminDetail> {
    const formData = new FormData();
    formData.append("file", file);
    return apiFetch(`/api/admin/notices/${noticeId}/image`, {
        method: "PUT",
        body: formData,
    });
}

export function removeNoticeImage(
    noticeId: number,
): Promise<NoticeAdminDetail> {
    return apiFetch(`/api/admin/notices/${noticeId}/image`, {
        method: "DELETE",
    });
}

export function fetchOwnerNotices(
    page: number,
): Promise<PageResult<OwnerNotice, null>> {
    return apiFetch(`/api/owner/notices?${queryString({ page })}`);
}

/** 사장님 홈 모달에 띄울 공지. */
export function fetchNoticePopups(): Promise<OwnerNotice[]> {
    return apiFetch("/api/owner/notices/popups");
}
