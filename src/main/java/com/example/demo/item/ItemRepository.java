package com.example.demo.item;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemRepository extends JpaRepository<ItemEntity, Long> {

    List<ItemEntity> findByType(String type);

    List<ItemEntity> findByStatus(String status);

    List<ItemEntity> findByTypeAndStatus(String type, String status);
}
