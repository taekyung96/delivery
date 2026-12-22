package com.delivery.file.service;

import com.delivery.file.vo.StoredFileVo;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/**
 * 이미지 업로드·조회 (ADR 0008). 타 도메인(가게·메뉴)은 이 인터페이스와 {@code attach_file_group_id}만 쓴다.
 */
public interface FileService {

    /**
     * 이미지를 검증·리사이즈해 저장하고 그룹에 연결한다. groupId가 없으면 새 그룹을 만든다.
     * 그룹 안의 기존 사용 중 파일은 use_yn='N' 처리한다 (D7).
     *
     * @param groupId 기존 첨부파일 그룹 ID. 처음 올리는 경우 null
     * @param purpose 저장 하위 폴더 — {@code store}, {@code menu} 등 (ADR 0008)
     * @return 파일이 속한 첨부파일 그룹 ID (새로 만들었으면 새 ID)
     */
    Long replaceImage(Long groupId, String purpose, MultipartFile file);

    /** 그룹 안에서 지금 사용 중인 대표 파일(표시 순서 1번)의 ID. 그룹이 없거나 활성 파일이 없으면 빈 값. */
    Optional<Long> findActiveFileId(Long groupId);

    /**
     * 여러 그룹의 대표 파일 ID를 쿼리 한 번으로 찾는다.
     * @return 그룹 ID → 파일 ID. 활성 파일이 없는 그룹은 들어 있지 않다
     */
    Map<Long, Long> findActiveFileIds(Collection<Long> groupIds);

    /** 파일 바이트와 MIME 타입. 삭제 표시(use_yn='N')됐거나 없으면 빈 값. */
    Optional<StoredFileVo> loadFile(Long attachFileId);
}
