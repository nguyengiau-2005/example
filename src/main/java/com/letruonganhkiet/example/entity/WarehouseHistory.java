package com.letruonganhkiet.example.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "warehouse_history")
public class WarehouseHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;

    private Integer quantity; // Số lượng thay đổi

    @Enumerated(EnumType.STRING)
    private Type type; // IMPORT (Nhập) hoặc EXPORT (Xuất)

    private String note; // Ghi chú (ví dụ: Nhập hàng mới về, Xuất hủy hàng lỗi...)

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public enum Type {
        IMPORT, EXPORT
    }
}