package com.delivery.file.vo;

/**
 * 검증·리사이즈·JPEG 재저장을 마친 이미지 바이트.
 */
public record ProcessedImageVo(byte[] bytes, String contentType) {
}
