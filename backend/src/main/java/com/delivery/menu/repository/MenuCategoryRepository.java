package com.delivery.menu.repository;

import com.delivery.menu.entity.MenuCategoryEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 메뉴 카테고리 저장·조회.
 */
public interface MenuCategoryRepository extends JpaRepository<MenuCategoryEntity, Long> {

    /** 가게의 카테고리를 화면 순서로 조회한다. */
    @Query("select c from MenuCategoryEntity c where c.storeId = :storeId order by c.sortOrder, c.menuCategoryId")
    List<MenuCategoryEntity> findByStoreIdInDisplayOrder(@Param("storeId") Long storeId);

    /** 카테고리를 참조·변경하는 트랜잭션이 먼저 부른다. 교착을 피하려 ID 순으로 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from MenuCategoryEntity c where c.storeId = :storeId order by c.menuCategoryId")
    List<MenuCategoryEntity> lockAllByStoreId(@Param("storeId") Long storeId);
}
