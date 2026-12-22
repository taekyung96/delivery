package com.delivery.store.service;

import com.delivery.global.response.PageResponseVo;
import com.delivery.store.vo.StoreAdminCountsVo;
import com.delivery.store.vo.StoreAdminInfoVo;
import com.delivery.store.vo.StoreAdminListItemResponseVo;

/**
 * 운영자 가게 조회. 사용 중인 가게를 읽기만 한다.
 */
public interface StoreAdminService {

    /**
     * @param status OPEN | CLOSED, 전체면 null
     * @param q      가게 이름 또는 사장님 이름 부분 검색
     */
    PageResponseVo<StoreAdminListItemResponseVo, StoreAdminCountsVo> listStores(String status, String q, int page);

    /** 가게 1곳. 없으면 STORE_NOT_FOUND. */
    StoreAdminInfoVo getStore(Long storeId);
}
