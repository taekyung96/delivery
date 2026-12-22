package com.delivery.menu.entity;

import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.type.YesNoConverter;

/**
 * 메뉴 옵션 선택지(순한맛, 치즈 가루 등). 품절은 메뉴 저장과 별개로 바꾼다.
 */
@Entity
// 바뀐 컬럼만 UPDATE — 메뉴 저장이 품절 값을 옛값으로 덮지 않게 한다
@DynamicUpdate
@Table(name = "tb_menu_option")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MenuOptionEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "menu_option_id")
    private Long menuOptionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "menu_option_group_id", nullable = false)
    private MenuOptionGroupEntity group;

    @Column(name = "option_name", nullable = false, length = 30)
    private String optionName;

    @Column(name = "extra_amount", nullable = false)
    private long extraAmount;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "sold_out_yn", nullable = false)
    private boolean soldOut;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    public static MenuOptionEntity create(MenuOptionGroupEntity group) {
        MenuOptionEntity option = new MenuOptionEntity();
        option.group = group;
        return option;
    }

    public void update(String optionName, long extraAmount, int sortOrder) {
        this.optionName = optionName;
        this.extraAmount = extraAmount;
        this.sortOrder = sortOrder;
    }

    public void changeSoldOut(boolean soldOut) {
        this.soldOut = soldOut;
    }
}
