package com.delivery.file.service.impl;

import com.delivery.file.entity.AttachFileEntity;
import com.delivery.file.image.ImageProcessor;
import com.delivery.file.repository.AttachFileRepository;
import com.delivery.file.service.FileService;
import com.delivery.file.storage.FileStorage;
import com.delivery.file.vo.ProcessedImageVo;
import com.delivery.file.vo.StoredFileVo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 이미지 업로드·조회 구현. 저장 순서는 ① 검증·리사이즈(메모리) → ② 파일 저장(디스크) →
 * ③ 트랜잭션(메타데이터 저장)이다. ③이 실패하면 ②에서 저장한 파일을 지워 고아 파일을 막는다.
 */
@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {

    /** 저장 하위 경로의 연·월 부분 — {용도}/{yyyy}/{MM}/ (ADR 0008). */
    private static final DateTimeFormatter DIR_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy/MM/");
    private static final String DEFAULT_ORIGINAL_NAME = "image";

    private final ImageProcessor imageProcessor;
    private final FileStorage fileStorage;
    private final AttachFileRepository attachFileRepository;
    private final AttachFileWriter attachFileWriter;
    private final Clock clock;

    @Override
    public Long replaceImage(Long groupId, String purpose, MultipartFile file) {
        ProcessedImageVo processed = imageProcessor.process(file);
        String storedName = UUID.randomUUID() + ".jpg";
        String dirPath = purpose + "/" + DIR_DATE_FORMATTER.format(OffsetDateTime.now(clock));
        fileStorage.store(dirPath, storedName, processed.bytes());
        try {
            String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename()
                    : DEFAULT_ORIGINAL_NAME;
            return attachFileWriter.write(groupId, originalName, storedName, dirPath, processed.contentType(),
                    processed.bytes().length);
        } catch (RuntimeException e) {
            fileStorage.delete(dirPath, storedName);
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findActiveFileId(Long groupId) {
        if (groupId == null) {
            return Optional.empty();
        }
        return attachFileRepository.findActiveByGroupIdOrderBySortOrder(groupId).stream()
                .findFirst()
                .map(AttachFileEntity::getAttachFileId);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Long> findActiveFileIds(Collection<Long> groupIds) {
        if (groupIds.isEmpty()) {
            return Map.of();
        }
        // 표시 순서대로 읽으므로 그룹마다 먼저 나온 파일이 대표다
        return attachFileRepository.findActiveByGroupIdsOrderBySortOrder(groupIds).stream()
                .collect(Collectors.toMap(AttachFileEntity::getAttachFileGroupId, AttachFileEntity::getAttachFileId,
                        (first, second) -> first));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StoredFileVo> loadFile(Long attachFileId) {
        return attachFileRepository.findActiveById(attachFileId)
                .map(f -> new StoredFileVo(fileStorage.read(f.getFilePath(), f.getStoredName()), f.getContentType()));
    }
}
