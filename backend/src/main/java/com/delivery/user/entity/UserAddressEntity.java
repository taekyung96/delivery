package com.delivery.user.entity;

import com.delivery.global.crypto.EncryptConverter;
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
import org.hibernate.type.YesNoConverter;

/**
 * 손님이 저장한 배송지. 주문에는 값이 복사되므로 고치거나 지워도 지난 주문은 바뀌지 않는다.
 */
@Entity
@Table(name = "tb_user_address")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAddressEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_address_id")
    private Long userAddressId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "address_name", nullable = false, length = 20)
    private String addressName;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "address_enc", nullable = false)
    private String address;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "address_detail_enc")
    private String addressDetail;

    @Convert(converter = EncryptConverter.class)
    @Column(name = "receiver_phone_enc", nullable = false)
    private String receiverPhone;

    @Convert(converter = YesNoConverter.class)
    @Column(name = "default_yn", nullable = false)
    private boolean defaultAddress;

    public static UserAddressEntity create(Long userId, String addressName, String address, String addressDetail,
                                           String receiverPhone) {
        UserAddressEntity entity = new UserAddressEntity();
        entity.userId = userId;
        entity.change(addressName, address, addressDetail, receiverPhone);
        return entity;
    }

    public void change(String addressName, String address, String addressDetail, String receiverPhone) {
        this.addressName = addressName;
        this.address = address;
        this.addressDetail = addressDetail;
        this.receiverPhone = receiverPhone;
    }

    public void markDefault() {
        this.defaultAddress = true;
    }

    public void unmarkDefault() {
        this.defaultAddress = false;
    }
}
