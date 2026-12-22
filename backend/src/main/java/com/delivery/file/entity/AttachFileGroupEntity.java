package com.delivery.file.entity;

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
 * 첨부파일 그룹 — 여러 파일을 하나로 묶는 단위 (ADR 0008). 사용하는 쪽(가게·메뉴)은 이 ID만 가진다.
 */
@Entity
@Table(name = "tb_attach_file_group")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AttachFileGroupEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "attach_file_group_id")
    private Long attachFileGroupId;

    /** false면 로그인 없는 조회(/api/files)에서 보이지 않는다. */
    @Convert(converter = YesNoConverter.class)
    @Column(name = "public_yn", nullable = false, updatable = false)
    private boolean publicAccess = true;

    /** 사진 묶음 — 누구나 볼 수 있다. */
    public static AttachFileGroupEntity create() {
        return new AttachFileGroupEntity();
    }

    /** 첨부파일 묶음 — 권한을 확인한 API로만 내려 준다. */
    public static AttachFileGroupEntity createPrivate() {
        AttachFileGroupEntity group = new AttachFileGroupEntity();
        group.publicAccess = false;
        return group;
    }
}
