package com.example.demo.claim;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClaimRepository extends JpaRepository<ClaimEntity, Long> {

    List<ClaimEntity> findByItemIdAndStatus(Long itemId, String status);

    /** 前端展示某物品下的全部认领 */
    List<ClaimEntity> findByItemIdOrderByIdDesc(Long itemId);
}
