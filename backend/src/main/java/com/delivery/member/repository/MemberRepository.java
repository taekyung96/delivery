package com.delivery.member.repository;

import com.delivery.member.entity.MemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 회원 저장·조회.
 */
public interface MemberRepository extends JpaRepository<MemberEntity, Long> {

    Optional<MemberEntity> findByEmailHash(String emailHash);

    boolean existsByEmailHash(String emailHash);
}
