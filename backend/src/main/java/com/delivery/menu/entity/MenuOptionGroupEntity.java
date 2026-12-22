package com.delivery.menu.entity;

import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.type.YesNoConverter;

import java.util.ArrayList;
import java.util.List;

/**
 * 메뉴 옵션 그룹(맛, 추가 토핑 등). 지우면 선택지까지 행을 지운다 — 주문에는 복사본이 남는다 (ADR 0030).
 */
@Entity
@Table(name = "tb_menu_option_group")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MenuOptionGroupEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "menu_option_group_id")
    private Long menuOptionGroupId;

    @Column(name = "menu_id", nullable = false)
    private Long menuId;

    @Column(name = "option_group_name", nullable = false, length = 30)
    private String optionGroupName;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "required_yn", nullable = false)
    private boolean required;

    @Column(name = "max_select_count", nullable = false)
    private int maxSelectCount;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc, menuOptionId asc")
    private List<MenuOptionEntity> options = new ArrayList<>();

    public static MenuOptionGroupEntity create(Long menuId) {
        MenuOptionGroupEntity group = new MenuOptionGroupEntity();
        group.menuId = menuId;
        return group;
    }

    public void update(String optionGroupName, boolean required, int maxSelectCount, int sortOrder) {
        this.optionGroupName = optionGroupName;
        this.required = required;
        this.maxSelectCount = maxSelectCount;
        this.sortOrder = sortOrder;
    }

    /** 선택지를 요청한 목록으로 바꾼다. 빠진 선택지는 행이 지워진다. */
    public void replaceOptions(List<MenuOptionEntity> next) {
        options.retainAll(next);
        next.stream().filter(option -> !options.contains(option)).forEach(options::add);
        options.sort((a, b) -> Integer.compare(a.getSortOrder(), b.getSortOrder()));
    }
}
