package com.delivery.ipaccess.repository;

import com.delivery.ipaccess.entity.AdminAllowedIpEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AdminAllowedIpRepository extends JpaRepository<AdminAllowedIpEntity, Long> {

    boolean existsByAllowedIp(String allowedIp);

    @Query("SELECT i.allowedIp FROM AdminAllowedIpEntity i")
    List<String> findAllIps();
}
