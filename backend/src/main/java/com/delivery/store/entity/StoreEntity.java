package com.delivery.store.entity;

import com.delivery.global.entity.BaseTimeEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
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

/**
 * 가게. 사장님 1명당 1개(owner_user_id UK, V7)다.
 */
@Entity
@Table(name = "tb_store")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StoreEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "store_id")
    private Long storeId;

    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;

    @Column(name = "store_name", nullable = false, length = 100)
    private String storeName;

    /** 가게 분류 (1~3개, ADR 0024). 코드 그룹 STORE_CATEGORY의 코드 값이다. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tb_store_category", joinColumns = @JoinColumn(name = "store_id"))
    @Column(name = "category_code", nullable = false, length = 30)
    private Set<String> categoryCodes = new HashSet<>();

    @Column(name = "min_order_amount", nullable = false)
    private long minOrderAmount;

    @Column(name = "delivery_fee", nullable = false)
    private long deliveryFee;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "open_yn", nullable = false)
    private boolean open;

    @Column(name = "image_attach_file_group_id")
    private Long imageAttachFileGroupId;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "use_yn", nullable = false)
    private boolean use = true;

    private StoreEntity(Long ownerUserId, String storeName, Set<String> categoryCodes, long minOrderAmount,
                         long deliveryFee) {
        this.ownerUserId = ownerUserId;
        this.storeName = storeName;
        this.categoryCodes.addAll(categoryCodes);
        this.minOrderAmount = minOrderAmount;
        this.deliveryFee = deliveryFee;
    }

    /** 사장님이 처음 저장할 때 가게를 만든다 (D1). 영업 상태는 기본 꺼짐(준비 중)이다. */
    public static StoreEntity create(Long ownerUserId, String storeName, Set<String> categoryCodes, long minOrderAmount,
                                      long deliveryFee) {
        return new StoreEntity(ownerUserId, storeName, categoryCodes, minOrderAmount, deliveryFee);
    }

    /** 기본 정보·주문 조건을 바꾼다. 영업 상태·대표 사진은 별도 메서드로 바꾼다. */
    public void updateInfo(String storeName, Set<String> categoryCodes, long minOrderAmount, long deliveryFee) {
        this.storeName = storeName;
        this.categoryCodes.retainAll(categoryCodes);
        this.categoryCodes.addAll(categoryCodes);
        this.minOrderAmount = minOrderAmount;
        this.deliveryFee = deliveryFee;
    }

    /** 영업 상태를 켜고 끈다 (D3). 꺼지면 손님 화면에 "준비 중"으로 보이고 새 주문을 받지 않는다. */
    public void changeOpen(boolean open) {
        this.open = open;
    }

    /** 처음 대표 사진을 올릴 때 첨부파일 그룹을 연결한다. 이후 교체는 그룹 ID가 그대로라 다시 부를 필요가 없다. */
    public void linkImageGroup(Long imageAttachFileGroupId) {
        this.imageAttachFileGroupId = imageAttachFileGroupId;
    }
}
