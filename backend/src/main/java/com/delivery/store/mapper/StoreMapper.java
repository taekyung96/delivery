package com.delivery.store.mapper;

import com.delivery.store.vo.StoreAdminCountsVo;
import com.delivery.store.vo.StoreAdminListRowVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 운영자 가게 목록 조회. 조회 전용.
 */
@Mapper
public interface StoreMapper {

    /** 최근 등록순. status는 OPEN·CLOSED, 전체면 null. */
    List<StoreAdminListRowVo> findStores(@Param("status") String status, @Param("nameLike") String nameLike,
            @Param("offset") long offset, @Param("limit") int limit);

    StoreAdminCountsVo countStores(@Param("nameLike") String nameLike);
}
