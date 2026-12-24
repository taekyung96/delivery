package com.delivery.adminrole.entity;

import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 왼쪽 메뉴의 묶음. */
@Entity
@Table(name = "tb_admin_menu_group")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminMenuGroupEntity extends BaseTimeEntity {

    @Id
    @Column(name = "menu_group_code", length = 30)
    private String menuGroupCode;

    @Column(name = "menu_group_name", nullable = false, length = 20)
    private String menuGroupName;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    public void rename(String name) {
        this.menuGroupName = name;
    }

    public void moveTo(int order) {
        this.displayOrder = order;
    }
}
