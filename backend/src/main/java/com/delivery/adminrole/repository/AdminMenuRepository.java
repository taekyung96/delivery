package com.delivery.adminrole.repository;

import com.delivery.adminrole.entity.AdminMenuEntity;
import com.delivery.adminrole.security.AdminMenu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdminMenuRepository extends JpaRepository<AdminMenuEntity, AdminMenu> {

    List<AdminMenuEntity> findAllByOrderByDisplayOrder();
}
