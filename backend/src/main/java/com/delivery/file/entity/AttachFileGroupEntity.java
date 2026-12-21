package com.delivery.file.entity;

import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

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

    public static AttachFileGroupEntity create() {
        return new AttachFileGroupEntity();
    }
}
