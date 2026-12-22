package com.delivery.menu.entity;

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
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.type.YesNoConverter;

/**
 * 메뉴. 가게 1개에 여러 메뉴가 속한다. 삭제는 숨김 처리(use_yn='N')다 — 주문 이력(tb_order_item)이
 * 메뉴를 참조하므로 행을 지우지 않는다 (D5).
 */
@Entity
// 바뀐 컬럼만 UPDATE — 품절 전환·삭제가 그사이 저장된 카테고리·순서를 옛값으로 덮지 않게 한다
@DynamicUpdate
@Table(name = "tb_menu")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MenuEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "menu_id")
    private Long menuId;

    @Column(name = "store_id", nullable = false)
    private Long storeId;

    /** 없으면 "분류 없음". */
    @Column(name = "menu_category_id")
    private Long menuCategoryId;

    /** 카테고리 안 표시 순서. */
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "menu_name", nullable = false, length = 100)
    private String menuName;

    @Column(name = "menu_description", length = 100)
    private String menuDescription;

    @Column(name = "menu_price", nullable = false)
    private long menuPrice;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "sold_out_yn", nullable = false)
    private boolean soldOut;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "signature_yn", nullable = false)
    private boolean signature;

    @Column(name = "image_attach_file_group_id")
    private Long imageAttachFileGroupId;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "use_yn", nullable = false)
    private boolean use = true;

    private MenuEntity(Long storeId, String menuName, String menuDescription, long menuPrice) {
        this.storeId = storeId;
        this.menuName = menuName;
        this.menuDescription = menuDescription;
        this.menuPrice = menuPrice;
    }

    /** 새 메뉴를 만든다. 품절 여부는 기본 판매 중(false)이다. */
    public static MenuEntity create(Long storeId, String menuName, String menuDescription, long menuPrice) {
        return new MenuEntity(storeId, menuName, menuDescription, menuPrice);
    }

    /** 이름·설명·가격을 바꾼다. 품절 상태·대표 사진은 별도 메서드로 바꾼다. */
    public void updateInfo(String menuName, String menuDescription, long menuPrice) {
        this.menuName = menuName;
        this.menuDescription = menuDescription;
        this.menuPrice = menuPrice;
    }

    /** 카테고리와 그 안의 순서를 바꾼다. */
    public void moveTo(Long menuCategoryId, int sortOrder) {
        this.menuCategoryId = menuCategoryId;
        this.sortOrder = sortOrder;
    }

    /** 품절 여부를 즉시 전환한다 (D3). 저장 버튼과 무관하다. */
    public void changeSoldOut(boolean soldOut) {
        this.soldOut = soldOut;
    }

    /** 대표 메뉴 표시를 켜거나 끈다. 가게당 개수 제한은 서비스가 확인한다. */
    public void changeSignature(boolean signature) {
        this.signature = signature;
    }

    /** 처음 대표 사진을 올릴 때 첨부파일 그룹을 연결한다. 이후 교체는 그룹 ID가 그대로라 다시 부를 필요가 없다. */
    public void linkImageGroup(Long imageAttachFileGroupId) {
        this.imageAttachFileGroupId = imageAttachFileGroupId;
    }

    /** 숨김 삭제(use_yn='N') — 목록·주문에서 제외된다 (D5). */
    public void delete() {
        this.use = false;
    }
}
