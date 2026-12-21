package com.delivery.menu.repository;

import com.delivery.menu.entity.MenuEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 메뉴 저장·조회.
 */
public interface MenuRepository extends JpaRepository<MenuEntity, Long> {

    /** 가게의 삭제되지 않은 메뉴를 등록순(menu_id 오름차순)으로 조회한다 (D2). */
    @Query("select m from MenuEntity m where m.storeId = :storeId and m.use = true order by m.menuId asc")
    List<MenuEntity> findActiveByStoreIdOrderByMenuIdAsc(@Param("storeId") Long storeId);

    /** 로그인한 사장님 가게에 속한 메뉴만 찾는다 — 남의 메뉴 ID면 빈 값이 되어 MENU_NOT_FOUND로 이어진다 (D6). */
    @Query("select m from MenuEntity m where m.menuId = :menuId and m.storeId = :storeId and m.use = true")
    Optional<MenuEntity> findActiveByMenuIdAndStoreId(@Param("menuId") Long menuId, @Param("storeId") Long storeId);
}
