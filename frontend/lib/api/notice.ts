import { apiBlob, apiFetch } from "@/lib/api/client";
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

/** 첨부파일 1개를 올린다. 같은 key로 다시 보내면 한 번만 올라간다. 새 파일 ID를 돌려준다. */
export function uploadNoticeFile(
    noticeId: number,
    file: File,
    key: string,
): Promise<number> {
    const formData = new FormData();
    formData.append("file", file);
    return apiFetch(`/api/admin/notices/${noticeId}/files`, {
        method: "POST",
        headers: { "Idempotency-Key": key },
        body: formData,
    });
}

export function removeNoticeFile(
    noticeId: number,
    attachFileId: number,
): Promise<NoticeAdminDetail> {
    return apiFetch(`/api/admin/notices/${noticeId}/files/${attachFileId}`, {
        method: "DELETE",
    });
}

export function downloadOwnerNoticeFile(
    noticeId: number,
    attachFileId: number,
): Promise<Blob> {
    return apiBlob(`/api/owner/notices/${noticeId}/files/${attachFileId}`);
}

export function fetchUnreadNoticeCount(): Promise<number> {
    return apiFetch("/api/owner/notices/unread-count");
}

export function markNoticeRead(noticeId: number): Promise<void> {
    return apiFetch(`/api/owner/notices/${noticeId}/read`, { method: "PUT" });
}

export function markAllNoticesRead(): Promise<void> {
    return apiFetch("/api/owner/notices/read-all", { method: "PUT" });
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
