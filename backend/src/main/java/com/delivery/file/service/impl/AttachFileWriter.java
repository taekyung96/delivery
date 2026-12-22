package com.delivery.file.service.impl;

import com.delivery.file.entity.AttachFileEntity;
import com.delivery.file.entity.AttachFileGroupEntity;
import com.delivery.file.repository.AttachFileGroupRepository;
import com.delivery.file.repository.AttachFileRepository;
import com.delivery.file.vo.CheckedFileVo;
import com.delivery.global.exception.BusinessException;
import com.delivery.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 첨부파일 메타데이터의 DB 쓰기 1건을 트랜잭션으로 묶는다(그룹 생성 → 기존 파일 비활성화 → 새 파일 등록).
 * {@link FileServiceImpl}이 파일을 디스크에 저장(트랜잭션 밖)한 뒤 호출한다.
 */
@Component
@RequiredArgsConstructor
class AttachFileWriter {

    private final AttachFileGroupRepository attachFileGroupRepository;
    private final AttachFileRepository attachFileRepository;

    @Transactional
    public Long write(Long groupId, String originalName, String storedName, String dirPath, String contentType,
                       long fileSize) {
        Long resolvedGroupId = groupId != null
                ? groupId
                : attachFileGroupRepository.save(AttachFileGroupEntity.create()).getAttachFileGroupId();
        attachFileRepository.findActiveByGroupIdOrderBySortOrder(resolvedGroupId)
                .forEach(AttachFileEntity::deactivate);
        attachFileRepository.save(
                AttachFileEntity.create(resolvedGroupId, originalName, storedName, dirPath, contentType, fileSize));
        return resolvedGroupId;
    }

    /**
     * 묶음에 파일을 더한다. 묶음 행을 잠근 뒤 세므로 동시에 올려도 maxCount를 넘지 않는다.
     *
     * @param afterSave 같은 트랜잭션에서 이어서 할 일 (작업 기록)
     * @return 새 파일 ID
     */
    @Transactional
    public Long append(Long groupId, CheckedFileVo file, String storedName, String dirPath, int maxCount,
            Runnable afterSave) {
        attachFileGroupRepository.findByIdForUpdate(groupId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        List<AttachFileEntity> files = attachFileRepository.findActiveByGroupIdOrderBySortOrder(groupId);
        if (files.size() >= maxCount) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "첨부파일은 " + maxCount + "개까지 올릴 수 있어요");
        }
        AttachFileEntity added = AttachFileEntity.create(groupId, file.fileName(), storedName, dirPath,
                file.contentType(), file.content().length);
        added.placeAt(files.isEmpty() ? 0 : files.getLast().getSortOrder() + 1);
        Long fileId = attachFileRepository.save(added).getAttachFileId();
        afterSave.run();
        return fileId;
    }
}
