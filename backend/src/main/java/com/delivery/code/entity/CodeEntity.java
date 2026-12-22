package com.delivery.code.entity;

import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.type.YesNoConverter;

import java.io.Serializable;
import java.util.Objects;

/**
 * 표시용 코드 값 — 그룹 안의 코드 1건 (ADR 0005). 로직이 걸린 상태값은 Java enum으로 관리하고,
 * 이 테이블은 화면 표시만 하는 값(가게 분류 등)을 담는다. 삭제하지 않고 사용 안 함으로 바꾼다 (ADR 0036).
 */
@Entity
@Table(name = "tb_code")
@IdClass(CodeEntity.CodeId.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CodeEntity extends BaseTimeEntity {

    @Id
    @Column(name = "group_code", length = 30)
    private String groupCode;

    @Id
    @Column(name = "code", length = 30)
    private String code;

    @Column(name = "code_name", nullable = false, length = 50)
    private String codeName;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "use_yn", nullable = false)
    private boolean use;

    public static CodeEntity create(String groupCode, String code, String codeName, int sortOrder) {
        CodeEntity entity = new CodeEntity();
        entity.groupCode = groupCode;
        entity.code = code;
        entity.codeName = codeName;
        entity.sortOrder = sortOrder;
        entity.use = true;
        return entity;
    }

    public void rename(String codeName) {
        this.codeName = codeName;
    }

    public void changeUse(boolean use) {
        this.use = use;
    }

    public void changeSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    /**
     * 복합키(group_code, code).
     */
    @Getter
    @NoArgsConstructor
    public static class CodeId implements Serializable {

        private String groupCode;
        private String code;

        public CodeId(String groupCode, String code) {
            this.groupCode = groupCode;
            this.code = code;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof CodeId codeId)) {
                return false;
            }
            return Objects.equals(groupCode, codeId.groupCode) && Objects.equals(code, codeId.code);
        }

        @Override
        public int hashCode() {
            return Objects.hash(groupCode, code);
        }
    }
}
