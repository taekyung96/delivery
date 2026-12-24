package com.delivery.ipaccess.entity;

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

/** 운영자 페이지에 접속할 수 있는 IP 하나 또는 대역. */
@Entity
@Table(name = "tb_admin_allowed_ip")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminAllowedIpEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "admin_allowed_ip_id")
    private Long adminAllowedIpId;

    @Column(name = "allowed_ip", nullable = false, length = 50)
    private String allowedIp;

    @Column(name = "allowed_ip_memo", nullable = false, length = 30)
    private String allowedIpMemo;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    public static AdminAllowedIpEntity create(String allowedIp, String memo, Long adminUserId) {
        AdminAllowedIpEntity entity = new AdminAllowedIpEntity();
        entity.allowedIp = allowedIp;
        entity.allowedIpMemo = memo;
        entity.createdByUserId = adminUserId;
        return entity;
    }
}
