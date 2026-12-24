package com.delivery.file.vo;

/** 내려받을 첨부파일. */
public record DownloadFileVo(String fileName, String contentType, byte[] content) {
}
