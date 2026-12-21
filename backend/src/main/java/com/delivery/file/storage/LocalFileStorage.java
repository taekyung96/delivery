package com.delivery.file.storage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 서버 경로에 파일을 저장하는 구현체 (ADR 0008). 경로는 {@code file.local-path} 기준이다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "file", name = "storage", havingValue = "local", matchIfMissing = true)
public class LocalFileStorage implements FileStorage {

    private final FileProperties fileProperties;

    @Override
    public void store(String dirPath, String fileName, byte[] content) {
        try {
            Path dir = root().resolve(dirPath);
            Files.createDirectories(dir);
            Files.write(dir.resolve(fileName), content);
        } catch (IOException e) {
            throw new IllegalStateException("파일 저장에 실패했어요", e);
        }
    }

    @Override
    public byte[] read(String dirPath, String fileName) {
        try {
            return Files.readAllBytes(root().resolve(dirPath).resolve(fileName));
        } catch (IOException e) {
            throw new IllegalStateException("파일을 읽지 못했어요", e);
        }
    }

    @Override
    public void delete(String dirPath, String fileName) {
        try {
            Files.deleteIfExists(root().resolve(dirPath).resolve(fileName));
        } catch (IOException e) {
            // 고아 파일 정리 실패는 요청을 막지 않는다 — 예외 메시지에 경로가 섞이므로 예외 종류만 남긴다
            log.warn("고아 파일 삭제에 실패했어요: reason={}", e.getClass().getSimpleName());
        }
    }

    private Path root() {
        return Path.of(fileProperties.localPath());
    }
}
