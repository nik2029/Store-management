package com.storesphere.purchases.repository;

import com.storesphere.purchases.entity.GoodsReceivedNoteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface GoodsReceivedNoteRepository extends JpaRepository<GoodsReceivedNoteEntity, UUID> {
    List<GoodsReceivedNoteEntity> findAllByPoIdOrderByReceivedAtDesc(UUID poId);
}
