package com.delivery.menu.repository;

import com.delivery.menu.entity.MenuEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 메뉴 저장·조회.
 */
public interface MenuRepository extends JpaRepository<MenuEntity, Long> {

    /** 가게의 삭제되지 않은 메뉴를 화면 순서(카테고리 순 → 분류 없음 → 메뉴 순)로 조회한다. */
    @Query("""
            select m from MenuEntity m
            left join MenuCategoryEntity c on c.menuCategoryId = m.menuCategoryId
            where m.storeId = :storeId and m.use = true
            order by case when m.menuCategoryId is null then 1 else 0 end,
                     c.sortOrder, c.menuCategoryId, m.sortOrder, m.menuId
            """)
    List<MenuEntity> findActiveByStoreIdInDisplayOrder(@Param("storeId") Long storeId);

    /** 순서 저장·카테고리 삭제·대표 켜기용. 삭제된 메뉴까지 menu_id 순으로 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MenuEntity m where m.storeId = :storeId order by m.menuId")
    List<MenuEntity> lockAllByStoreId(@Param("storeId") Long storeId);

    /** 로그인한 사장님 가게에 속한 메뉴만 찾는다 — 남의 메뉴 ID면 빈 값이 되어 MENU_NOT_FOUND로 이어진다 (D6). */
    @Query("select m from MenuEntity m where m.menuId = :menuId and m.storeId = :storeId and m.use = true")
    Optional<MenuEntity> findActiveByMenuIdAndStoreId(@Param("menuId") Long menuId, @Param("storeId") Long storeId);

    /** 옵션 저장·옵션 품절용. {@link #findActiveByMenuIdAndStoreId}와 같고 메뉴 행을 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MenuEntity m where m.menuId = :menuId and m.storeId = :storeId and m.use = true")
    Optional<MenuEntity> lockActiveByMenuIdAndStoreId(@Param("menuId") Long menuId, @Param("storeId") Long storeId);
}
