package com.letruonganhkiet.example.repository;

import com.letruonganhkiet.example.entity.WarehouseHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface WarehouseHistoryRepository extends JpaRepository<WarehouseHistory, Long> {
    // Lấy lịch sử mới nhất xếp lên đầu
    List<WarehouseHistory> findAllByOrderByCreatedAtDesc();
}