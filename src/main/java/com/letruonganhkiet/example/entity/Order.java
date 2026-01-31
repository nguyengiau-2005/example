package com.letruonganhkiet.example.entity;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList; // Thêm ArrayList
import java.util.List;
import jakarta.persistence.*;
import lombok.*;
import com.letruonganhkiet.example.entity.enums.OrderStatus;
import com.letruonganhkiet.example.model.User;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Employee (Khách hàng/Nhân viên thực hiện)
    @ManyToOne
    @JoinColumn(name = "users_id")
    private User users;

    // QUAN TRỌNG: Thêm @Builder.Default để giữ giá trị mặc định khi dùng Builder
    @Builder.Default 
    @Enumerated(EnumType.STRING)
    private OrderStatus status = OrderStatus.PENDING;

    // QUAN TRỌNG: Thêm @Builder.Default để fix lỗi giá bị 0.00 trong MySQL
    @Builder.Default
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @ManyToOne
    @JoinColumn(name = "promotion_id")
    private Promotion promotion;

    @Lob
    private String notes;

    @Column(nullable = false, updatable = false) // createdAt không được update
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // Khởi tạo List để tránh NullPointerException khi dùng addItem()
    @Builder.Default
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    // Tự động set thời gian khi lưu vào DB
    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
        if (this.updatedAt == null) this.updatedAt = LocalDateTime.now();
        if (this.status == null) this.status = OrderStatus.PENDING;
        if (this.totalAmount == null) this.totalAmount = BigDecimal.ZERO;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // Helper methods
    public void addItem(OrderItem item) {
        if (items == null) items = new ArrayList<>();
        item.setOrder(this);
        this.items.add(item);
    }

    public void removeItem(OrderItem item) {
        item.setOrder(null);
        this.items.remove(item);
    }
}