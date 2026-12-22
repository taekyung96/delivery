package com.delivery.menu.entity;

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
 * 메뉴 카테고리. 가게별로 사장님이 만들며, 삭제하면 행을 지운다.
 */
@Entity
@Table(name = "tb_menu_category")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MenuCategoryEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "menu_category_id")
    private Long menuCategoryId;

    @Column(name = "store_id", nullable = false)
    private Long storeId;

    @Column(name = "menu_category_name", nullable = false, length = 20)
    private String menuCategoryName;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    private MenuCategoryEntity(Long storeId, String menuCategoryName, int sortOrder) {
        this.storeId = storeId;
        this.menuCategoryName = menuCategoryName;
        this.sortOrder = sortOrder;
    }

    public static MenuCategoryEntity create(Long storeId, String menuCategoryName, int sortOrder) {
        return new MenuCategoryEntity(storeId, menuCategoryName, sortOrder);
    }

    public void rename(String menuCategoryName) {
        this.menuCategoryName = menuCategoryName;
    }

    public void changeSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }
}
