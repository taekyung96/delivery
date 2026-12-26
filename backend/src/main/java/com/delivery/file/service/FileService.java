package com.delivery.file.service;

import com.delivery.file.vo.AttachFileVo;
import com.delivery.file.vo.CheckedFileVo;
import com.delivery.file.vo.DownloadFileVo;
import com.delivery.file.vo.StoredFileVo;
import org.springframework.web.multipart.MultipartFile;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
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

    /** 누구나 볼 수 있는 묶음의 파일. 첨부파일 묶음의 것, 삭제 표시됐거나 없는 것은 빈 값. */
    Optional<StoredFileVo> loadFile(Long attachFileId);

    /** 첨부파일 형식·크기를 확인한다. 받을 수 없으면 BusinessException. */
    CheckedFileVo checkAttachment(MultipartFile file);

    /** 로그인 없이 볼 수 없는 새 묶음. */
    Long createPrivateGroup();

    /**
     * 확인한 첨부파일을 저장해 묶음에 더한다. 이미 maxCount개면 거절한다.
     *
     * @param afterSave 파일 정보를 저장하는 트랜잭션에서 이어서 할 일
     * @return 새 파일 ID
     */
    Long addAttachment(Long groupId, String purpose, CheckedFileVo file, int maxCount, Runnable afterSave);

    /** 묶음에서 파일을 뺀다. 그 묶음의 파일이 아니면 NOT_FOUND. */
    void removeAttachment(Long groupId, Long attachFileId);

    /** 묶음별 첨부파일 목록(쿼리 한 번). 파일이 없는 묶음은 들어 있지 않다. */
    Map<Long, List<AttachFileVo>> findAttachments(Collection<Long> groupIds);

    /** 그 묶음의 파일 1건. 그룹이 없거나 그 묶음의 파일이 아니면 빈 값. */
    Optional<DownloadFileVo> loadAttachment(Long groupId, Long attachFileId);

    /** 기준 일시 전에 교체·삭제한 파일을 저장소와 DB에서 지운다. 저장소에서 못 지운 파일은 다음에 다시 지운다. */
    void deleteUnusedBefore(OffsetDateTime before);
}
