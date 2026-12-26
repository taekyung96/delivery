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
            Path file = resolve(dirPath, fileName);
            Files.createDirectories(file.getParent());
            Files.write(file, content);
        } catch (IOException e) {
            throw new IllegalStateException("파일 저장에 실패했어요", e);
        }
    }

    @Override
    public byte[] read(String dirPath, String fileName) {
        try {
            return Files.readAllBytes(resolve(dirPath, fileName));
        } catch (IOException e) {
            throw new IllegalStateException("파일을 읽지 못했어요", e);
        }
    }

    @Override
    public boolean delete(String dirPath, String fileName) {
        try {
            Files.deleteIfExists(resolve(dirPath, fileName));
            return true;
        } catch (IOException e) {
            // 고아 파일 정리 실패는 요청을 막지 않는다 — 예외 메시지에 경로가 섞이므로 예외 종류만 남긴다
            log.warn("고아 파일 삭제에 실패했어요: reason={}", e.getClass().getSimpleName());
            return false;
        }
    }

    /** 저장 루트 안의 파일 경로를 만든다. 루트 밖을 가리키면 거절한다. */
    private Path resolve(String dirPath, String fileName) {
        // 루트가 "."이면 normalize만으로는 빈 경로가 되므로 절대 경로로 바꿔 비교한다
        Path root = Path.of(fileProperties.localPath()).toAbsolutePath().normalize();
        Path file = root.resolve(dirPath).resolve(fileName).normalize();
        if (!file.startsWith(root)) {
            throw new IllegalArgumentException("저장 폴더 밖의 경로는 쓸 수 없어요");
        }
        return file;
    }
}
