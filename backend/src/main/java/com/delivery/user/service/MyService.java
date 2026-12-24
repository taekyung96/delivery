package com.delivery.user.service;

import com.delivery.user.vo.MyInfoResponseVo;
import com.delivery.user.vo.UserAddressResponseVo;
import com.delivery.user.vo.UserAddressSaveRequestVo;
import com.delivery.user.vo.UserAddressSaveResponseVo;

import java.util.List;

/**
 * 손님 본인의 정보와 배송지. 다른 손님의 배송지는 ADDRESS_NOT_FOUND.
 */
public interface MyService {

    MyInfoResponseVo findMyInfo(Long userId);

    void changeName(Long userId, String userName);

    /** 기본 배송지, 최근 등록 순서. 연락처는 가린다. */
    List<UserAddressResponseVo> findAddresses(Long userId);

    /** 수정·주문에 쓰는 한 건. 연락처 전체를 준다. */
    UserAddressResponseVo findAddress(Long userId, Long userAddressId);

    /** 첫 배송지는 자동으로 기본이 된다. 10곳이 차 있으면 ADDRESS_LIMIT. */
    UserAddressSaveResponseVo addAddress(Long userId, UserAddressSaveRequestVo request);

    void changeAddress(Long userId, Long userAddressId, UserAddressSaveRequestVo request);

    void changeDefaultAddress(Long userId, Long userAddressId);

    /** 기본 배송지를 지우면 가장 최근에 등록한 배송지가 기본이 된다. */
    void deleteAddress(Long userId, Long userAddressId);

    /**
     * 탈퇴한다. 개인정보를 지우고 모든 기기에서 로그아웃시킨다 (ADR 0047).
     * 진행 중인 주문이나 환불이 있으면 WITHDRAW_BLOCKED.
     */
    void withdraw(Long userId);
}
