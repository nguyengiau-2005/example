package com.letruonganhkiet.example.repository;

import com.letruonganhkiet.example.model.User;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param; // 👈 Quan trọng: Để dùng @Param
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // 🔍 Tìm theo username
    Optional<User> findByUsername(String username);

    // 🔍 Tìm theo email
    Optional<User> findByEmail(String email);

    // ✅ Kiểm tra trùng username hoặc email
    Boolean existsByUsername(String username);

    Boolean existsByEmail(String email);

    // 🟢 Lấy danh sách tất cả user còn hoạt động
    List<User> findByIsActiveTrue();

    // 🟡 Lấy danh sách user theo vai trò
    @Query("SELECT u FROM User u JOIN u.roles r WHERE r.name = :roleName")
    List<User> findUsersByRole(@Param("roleName") String roleName);

    // 🔴 Cập nhật trạng thái hoạt động của user
    @Transactional
    @Modifying
    @Query("UPDATE User u SET u.isActive = :status WHERE u.id = :id")
    int updateUserStatus(@Param("id") Long id, @Param("status") boolean status);

    // 🖼️ Cập nhật đường dẫn ảnh của user
    // Đây là hàm giúp bạn sửa lỗi 500 khi upload ảnh
    @Transactional
    @Modifying
    @Query("UPDATE User u SET u.imageUrl = :imageUrl WHERE u.id = :id")
    int updateUserImage(@Param("id") Long id, @Param("imageUrl") String imageUrl);

    // 🔍 Tìm kiếm nhân viên theo tên hoặc username (phục vụ search)
    // LOWER(...) để tìm kiếm không phân biệt hoa thường
    @Query("SELECT u FROM User u WHERE LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "OR LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<User> searchUsers(@Param("keyword") String keyword);

    // Thống kê Top 5 khách hàng chi tiêu nhiều nhất
    // Sử dụng o.users (theo entity Order bạn đã gửi)
    @Query("SELECT o.users.fullName, SUM(o.totalAmount) as totalSpent " +
            "FROM Order o WHERE o.status IN ('PAID', 'SERVED') " +
            "GROUP BY o.users.id, o.users.fullName " +
            "ORDER BY totalSpent DESC")
    List<Object[]> getTopSpenders(Pageable pageable);
}