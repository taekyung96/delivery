package com.delivery.file.repository;

import com.delivery.file.entity.AttachFileEntity;
import com.delivery.file.entity.AttachFileGroupEntity;
import com.delivery.support.TestTags;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** 지울 파일 조회가 사용 중이거나 막 바꾼 파일을 빼는지 실제 DB로 확인한다. */
@SpringBootTest
@Transactional
@Tag(TestTags.INTEGRATION)
class AttachFileRepositoryIntegrationTest {

    @Autowired
    private AttachFileRepository attachFileRepository;
    @Autowired
    private AttachFileGroupRepository attachFileGroupRepository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void findUnusedBefore_onlyOldInactiveFiles() {
        Long unusedOld = file(false, 25);
        Long unusedRecent = file(false, 23);
        Long usedOld = file(true, 25);

        assertThat(attachFileRepository.findUnusedBefore(OffsetDateTime.now().minusDays(1)))
                .extracting(AttachFileEntity::getAttachFileId)
                .contains(unusedOld)
                .doesNotContain(unusedRecent, usedOld);
    }

    private Long file(boolean use, int hoursAgo) {
        Long groupId = attachFileGroupRepository.save(AttachFileGroupEntity.create()).getAttachFileGroupId();
        AttachFileEntity file = AttachFileEntity.create(groupId, "a.jpg", UUID.randomUUID() + ".jpg", "menu/",
                "image/jpeg", 1);
        if (!use) {
            file.deactivate();
        }
        Long fileId = attachFileRepository.saveAndFlush(file).getAttachFileId();
        jdbcTemplate.update("UPDATE tb_attach_file SET updated_at = now() - make_interval(hours => ?) "
                + "WHERE attach_file_id = ?", hoursAgo, fileId);
        entityManager.clear();
        return fileId;
    }
}
