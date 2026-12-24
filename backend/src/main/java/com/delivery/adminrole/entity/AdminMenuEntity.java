package com.delivery.adminrole.entity;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.type.YesNoConverter;

/** 운영자 메뉴. 이름·순서·사용 여부만 바꾼다. */
@Entity
@Table(name = "tb_admin_menu")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminMenuEntity extends BaseTimeEntity {

    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "menu_code", length = 30)
    private AdminMenu menuCode;

    @Column(name = "menu_group_code", nullable = false, length = 30)
    private String menuGroupCode;

    @Column(name = "menu_name", nullable = false, length = 20)
    private String menuName;

    @Column(name = "menu_description", nullable = false, length = 100)
    private String menuDescription;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "use_yn", nullable = false)
    private boolean used;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "master_only_yn", nullable = false)
    private boolean masterOnly;

    public boolean isHideable() {
        return menuCode != AdminMenu.STAFF && menuCode != AdminMenu.SETTING && menuCode != AdminMenu.IP_ACCESS;
    }

    public void rename(String name) {
        this.menuName = name;
    }

    public void use(boolean used) {
        this.used = used;
    }

    public void moveTo(int order) {
        this.displayOrder = order;
    }
}
