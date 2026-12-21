package com.delivery.file.controller;

import com.delivery.file.service.FileService;
import com.delivery.file.vo.StoredFileVo;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 첨부파일 조회 API (ADR 0008). 가게·메뉴 사진은 비로그인 조회를 허용한다.
 */
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileApiController {

    /** 저장 파일명이 UUID라 내용이 바뀌지 않으므로 1년(브라우저 최대 수준) 캐시한다 (D6). */
    private static final String CACHE_CONTROL_VALUE = "public, max-age=31536000, immutable";

    private final FileService fileService;

    @GetMapping("/{attachFileId}")
    public ResponseEntity<byte[]> getFile(@PathVariable Long attachFileId) {
        StoredFileVo stored = fileService.loadFile(attachFileId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(stored.contentType()))
                .header(HttpHeaders.CACHE_CONTROL, CACHE_CONTROL_VALUE)
                .body(stored.content());
    }
}
