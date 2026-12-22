package com.delivery.adminrole.repository;

import com.delivery.adminrole.entity.AdminMenuGroupEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdminMenuGroupRepository extends JpaRepository<AdminMenuGroupEntity, String> {

    List<AdminMenuGroupEntity> findAllByOrderByDisplayOrder();
}
