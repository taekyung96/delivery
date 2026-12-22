package com.delivery.adminrole.entity;

import com.delivery.adminrole.security.AdminMenu;
import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.type.YesNoConverter;

import java.util.HashSet;
import java.util.Set;

/** 운영자 권한. 마스터는 메뉴 행 없이 모든 메뉴를 쓴다. */
@Entity
@Table(name = "tb_admin_role")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminRoleEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "admin_role_id")
    private Long adminRoleId;

    @Column(name = "role_name", nullable = false, length = 20)
    private String roleName;

    @Column(name = "role_level", nullable = false)
    private int roleLevel;

    @jakarta.persistence.Convert(converter = YesNoConverter.class)
    @Column(name = "master_yn", nullable = false)
    private boolean master;

    @ElementCollection
    @CollectionTable(name = "tb_admin_role_menu", joinColumns = @JoinColumn(name = "admin_role_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "menu_code", nullable = false, length = 30)
    private Set<AdminMenu> menuCodes = new HashSet<>();

    public static AdminRoleEntity create(String roleName, int roleLevel, Set<AdminMenu> menuCodes) {
        AdminRoleEntity role = new AdminRoleEntity();
        role.change(roleName, roleLevel, menuCodes);
        return role;
    }

    public void change(String roleName, int roleLevel, Set<AdminMenu> menuCodes) {
        this.roleName = roleName;
        this.roleLevel = roleLevel;
        this.menuCodes.retainAll(menuCodes);
        this.menuCodes.addAll(menuCodes);
    }
}
