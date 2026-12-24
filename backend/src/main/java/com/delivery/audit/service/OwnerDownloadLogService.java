package com.delivery.audit.service;

import com.delivery.audit.entity.OwnerDownloadType;

import java.time.OffsetDateTime;

/**
 * 사장님 엑셀 다운로드 기록 (ADR 0048). 파일을 만드는 트랜잭션에 함께 들어간다 — 기록이 실패하면 파일도 주지 않는다.
 */
public interface OwnerDownloadLogService {

    /**
     * 현재 요청의 IP로 기록한다. IP를 알 수 없으면 예외.
     *
     * @param condition 기간·상태. 검색어 내용은 넣지 않는다
     */
    void record(Long ownerUserId, OwnerDownloadType type, String condition, int rowCount);

    void deleteBefore(OffsetDateTime before);
}
