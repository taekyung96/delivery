package com.delivery.file.storage;

/**
 * 파일 저장소 (ADR 0008). 지금 구현체는 {@link LocalFileStorage} 하나 — 운영에서는 서버 경로를
 * 모든 WAS 컨테이너에 같은 경로로 마운트한다 (ADR 0007). 경로는 {@code dirPath}(하위 경로, 예:
 * {@code store/2026/12/})와 {@code fileName}(저장 파일명, UUID + 확장자)으로 나눈다.
 */
public interface FileStorage {

    void store(String dirPath, String fileName, byte[] content);

    byte[] read(String dirPath, String fileName);

    /**
     * 실패해도 예외를 던지지 않는다.
     * @return 파일이 남아 있지 않으면 true (처음부터 없던 경우 포함)
     */
    boolean delete(String dirPath, String fileName);
}
