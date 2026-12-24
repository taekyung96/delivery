package com.delivery.file.vo;

/** 화면에 보여 주는 첨부파일 1건. */
public record AttachFileVo(Long attachFileId, String fileName, long fileSize) {
}
