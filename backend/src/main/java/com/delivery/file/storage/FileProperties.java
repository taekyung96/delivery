package com.delivery.file.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 파일 저장 설정 (ADR 0008). {@code storage}로 구현체를 고르고({@code local} 뿐), {@code localPath}는
 * 프로파일별 저장 루트 경로다.
 */
@ConfigurationProperties(prefix = "file")
public record FileProperties(String storage, String localPath) {
}
