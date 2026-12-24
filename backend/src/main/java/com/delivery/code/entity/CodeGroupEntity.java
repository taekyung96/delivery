package com.delivery.code.entity;

import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 코드 묶음. 운영자가 만들거나 고치지 않고, 이름 조회와 항목 변경 시 잠금에 쓴다.
 */
@Entity
@Table(name = "tb_code_group")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CodeGroupEntity extends BaseTimeEntity {

    @Id
    @Column(name = "group_code", length = 30)
    private String groupCode;

    @Column(name = "group_name", nullable = false, length = 50)
    private String groupName;
}
