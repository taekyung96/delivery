package com.delivery.file.service.impl;

import com.delivery.file.entity.AttachFileEntity;
import com.delivery.file.repository.AttachFileRepository;
import com.delivery.file.storage.FileStorage;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 사용하지 않는 파일 정리가 저장소에서 지운 파일의 행만 지우는지 확인한다. */
class UnusedFileCleanupTest {

    private final AttachFileRepository repository = mock(AttachFileRepository.class);
    private final FileStorage storage = mock(FileStorage.class);
    private final FileServiceImpl fileService =
            new FileServiceImpl(null, storage, repository, null, null, null, null);

    @Test
    void keepsRowOfFileThatCouldNotBeDeleted() {
        OffsetDateTime before = OffsetDateTime.now();
        List<AttachFileEntity> files = List.of(file(1L, "deleted.jpg"), file(2L, "locked.jpg"));
        when(repository.findUnusedBefore(before)).thenReturn(files);
        when(storage.delete("menu/", "deleted.jpg")).thenReturn(true);
        when(storage.delete("menu/", "locked.jpg")).thenReturn(false);

        fileService.deleteUnusedBefore(before);

        verify(repository).deleteAllByIdInBatch(List.of(1L));
    }

    private static AttachFileEntity file(Long id, String storedName) {
        AttachFileEntity file = mock(AttachFileEntity.class);
        when(file.getAttachFileId()).thenReturn(id);
        when(file.getFilePath()).thenReturn("menu/");
        when(file.getStoredName()).thenReturn(storedName);
        return file;
    }
}
