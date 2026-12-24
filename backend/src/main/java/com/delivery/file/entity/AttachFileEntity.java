package com.delivery.file.entity;

import com.delivery.global.crypto.EncryptConverter;
import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.type.YesNoConverter;

/**
 * 첨부파일 — 서버 경로에 저장한 파일 1건의 정보 (ADR 0008). 원본 파일명은 암호화해서 저장한다 (ADR 0010).
 */
@Entity
@Table(name = "tb_attach_file")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AttachFileEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "attach_file_id")
    private Long attachFileId;

    @Column(name = "attach_file_group_id", nullable = false)
    private Long attachFileGroupId;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "original_name_enc", nullable = false)
    private String originalName;

    @Column(name = "stored_name", nullable = false, length = 100)
    private String storedName;

    @Column(name = "file_path", nullable = false, length = 500)
    private String filePath;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "use_yn", nullable = false)
    private boolean use = true;

    private AttachFileEntity(Long attachFileGroupId, String originalName, String storedName, String filePath,
                              String contentType, long fileSize) {
        this.attachFileGroupId = attachFileGroupId;
        this.originalName = originalName;
        this.storedName = storedName;
        this.filePath = filePath;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.sortOrder = 0;
    }

    /** 그룹에 속한 새 파일 1건을 만든다. 기본으로 사용 중(use_yn='Y') 상태다. */
    public static AttachFileEntity create(Long attachFileGroupId, String originalName, String storedName,
                                           String filePath, String contentType, long fileSize) {
        return new AttachFileEntity(attachFileGroupId, originalName, storedName, filePath, contentType, fileSize);
    }

    /** 묶음 안의 표시 순서를 정한다. */
    public void placeAt(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    /** 교체·삭제로 더는 쓰지 않는 파일을 표시한다 (D7). 실제 파일 삭제는 예약 작업이 한다. */
    public void deactivate() {
        this.use = false;
    }
}
