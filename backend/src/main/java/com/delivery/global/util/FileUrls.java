package com.delivery.global.util;

/**
 * 첨부파일 조회 주소.
 */
public final class FileUrls {

    private FileUrls() {
    }

    /** {@code GET /api/files/{id}} 경로. 파일이 없으면 null. */
    public static String of(Long attachFileId) {
        return attachFileId == null ? null : "/api/files/" + attachFileId;
    }
}
