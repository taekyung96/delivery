package com.delivery.file.vo;

/** 형식 검사를 통과한 첨부파일. fileName은 정리한 원본 이름, contentType은 확장자로 정한 값이다. */
public record CheckedFileVo(String fileName, String extension, String contentType, byte[] content) {
}
