package com.delivery.file.vo;

/**
 * 조회 API(GET /api/files/{id})가 응답할 파일 바이트와 MIME 타입.
 */
public record StoredFileVo(byte[] content, String contentType) {
}
