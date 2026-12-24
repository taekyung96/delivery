package com.delivery.menu.repository;

import com.delivery.menu.entity.MenuOptionGroupEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/**
 * 메뉴 옵션 그룹 저장·조회.
 */
public interface MenuOptionGroupRepository extends JpaRepository<MenuOptionGroupEntity, Long> {

    /** 여러 메뉴의 그룹을 선택지와 함께 한 번에 조회한다(표시 순서). */
    @Query("""
            select g from MenuOptionGroupEntity g left join fetch g.options
            where g.menuId in :menuIds
            order by g.sortOrder, g.menuOptionGroupId
            """)
    List<MenuOptionGroupEntity> findByMenuIdsWithOptions(@Param("menuIds") Collection<Long> menuIds);
}
