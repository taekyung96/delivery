package com.delivery.menu.repository;

import com.delivery.menu.entity.MenuOptionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * 메뉴 옵션 선택지 저장·조회.
 */
public interface MenuOptionRepository extends JpaRepository<MenuOptionEntity, Long> {

    /** 선택지가 속한 메뉴 ID. 메뉴를 잠그기 전에 쓰므로 Entity를 읽지 않는다. */
    @Query("select o.group.menuId from MenuOptionEntity o where o.menuOptionId = :menuOptionId")
    Optional<Long> findMenuId(@Param("menuOptionId") Long menuOptionId);
}
