package com.letruonganhkiet.example.repository;

import com.letruonganhkiet.example.entity.Order;
import com.letruonganhkiet.example.model.User;

// XÓA dòng cũ: import org.springframework.boot.autoconfigure.data.web.SpringDataWebProperties.Pageable;
// THAY BẰNG dòng dưới đây:
import org.springframework.data.domain.Pageable; 

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUsers(User users);
    List<Order> findByUsersId(Long usersId);

    // Thống kê số lượng đơn theo từng trạng thái
    @Query("SELECT o.status, COUNT(o) FROM Order o GROUP BY o.status")
    List<Object[]> countOrdersByStatus();

    // Tính tổng doanh thu của các đơn đã thanh toán (PAID hoặc SERVED)
    @Query("SELECT SUM(o.totalAmount) FROM Order o WHERE o.status IN ('PAID', 'SERVED')")
    BigDecimal calculateTotalRevenue();

    // Thống kê doanh thu theo từng tháng trong năm hiện tại
    @Query("SELECT MONTH(o.createdAt) as month, SUM(o.totalAmount) as amount " +
           "FROM Order o " +
           "WHERE o.status IN ('PAID', 'SERVED') AND YEAR(o.createdAt) = YEAR(CURRENT_DATE) " +
           "GROUP BY MONTH(o.createdAt) " +
           "ORDER BY MONTH(o.createdAt)")
    List<Object[]> getMonthlyRevenue();

    // Top sản phẩm bán chạy nhất
    @Query("SELECT i.product.name, SUM(i.quantity) as totalQty " +
           "FROM OrderItem i " +
           "JOIN i.order o " +
           "WHERE o.status IN ('PAID', 'SERVED') " +
           "GROUP BY i.product.name " +
           "ORDER BY totalQty DESC")
    List<Object[]> getTopSellingProducts(Pageable pageable);
}