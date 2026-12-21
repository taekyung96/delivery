package com.delivery.file.service.impl;

import com.delivery.file.entity.AttachFileEntity;
import com.delivery.file.entity.AttachFileGroupEntity;
import com.delivery.file.repository.AttachFileGroupRepository;
import com.delivery.file.repository.AttachFileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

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
}
