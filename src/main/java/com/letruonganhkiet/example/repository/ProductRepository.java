package com.letruonganhkiet.example.repository;

import com.letruonganhkiet.example.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    // 1. Thống kê hoa sắp hết hàng (số lượng < 10)
    @Query("SELECT p FROM Product p WHERE p.stockQuantity < 10")
    List<Product> findLowStockProducts();

    // 2. Thống kê doanh thu theo danh mục
    @Query("SELECT p.category.name, SUM(i.price * i.quantity) " +
           "FROM OrderItem i JOIN i.product p " +
           "WHERE i.order.status IN ('PAID', 'SERVED') " +
           "GROUP BY p.category.name")
    List<Object[]> getRevenueByCategory();

    // --- CÁC THỐNG KÊ PHỨC TẠP MỚI (TẬP TRUNG VÀO SẢN PHẨM & KHO) ---

    /**
     * 3. Phân tích lợi nhuận gộp ước tính trên từng sản phẩm (Profit Margin)
     * Giả sử bạn có trường costPrice (giá vốn). Nếu không, ta tính dựa trên giá bán hiện tại.
     * Trả về: [Tên sản phẩm, Tổng doanh thu, Lợi nhuận ước tính]
     */
    @Query("SELECT p.name, SUM(i.price * i.quantity), SUM((i.price - p.price * 0.7) * i.quantity) " + 
           "FROM OrderItem i JOIN i.product p " +
           "WHERE i.order.status = 'PAID' " +
           "GROUP BY p.id, p.name " +
           "ORDER BY SUM(i.price * i.quantity) DESC")
    List<Object[]> getProductProfitAnalysis();

    /**
     * 4. Thống kê sản phẩm "Bị lãng quên" (Sản phẩm có kho nhưng không có lượt xem hoặc không bán được trong X ngày)
     * Trả về danh sách sản phẩm tồn kho lâu ngày (Dead Stock)
     */
    @Query("SELECT p FROM Product p WHERE p.stockQuantity > 0 AND p.id NOT IN " +
           "(SELECT DISTINCT i.product.id FROM OrderItem i WHERE i.order.createdAt >= FUNCTION('DATE_SUB', CURRENT_DATE, 30))")
    List<Product> findStagnantProducts();

    /**
     * 5. Thống kê tỷ trọng giá trị kho hàng theo danh mục
     * Giúp chủ shop biết vốn đang tập trung ở nhóm hàng nào nhất (Ví dụ: Vốn nằm ở Hoa Lan nhiều hơn Hoa Hồng)
     * Trả về: [Tên danh mục, Tổng giá trị tồn kho]
     */
    @Query("SELECT c.name, SUM(p.price * p.stockQuantity) " +
           "FROM Product p JOIN p.category c " +
           "GROUP BY c.name")
    List<Object[]> getInventoryValueDistribution();

    /**
     * 6. Tìm sản phẩm có tốc độ tiêu thụ nhanh nhất (Inventory Turnover)
     * Tính bằng: Tổng số lượng bán ra / Số lượng tồn kho hiện tại
     * Trả về: [Tên sản phẩm, Chỉ số tốc độ bán]
     */
    @Query("SELECT p.name, (CAST(SUM(i.quantity) AS double) / NULLIF(p.stockQuantity, 0)) as turnoverRate " +
           "FROM OrderItem i JOIN i.product p " +
           "WHERE i.order.status = 'PAID' " +
           "GROUP BY p.id, p.name, p.stockQuantity " +
           "ORDER BY turnoverRate DESC")
    List<Object[]> getFastestMovingProducts();

    /**
     * 7. Thống kê biến động giá: Tìm sản phẩm có giá cao hơn mức trung bình của danh mục đó
     * Giúp xác định phân khúc hàng cao cấp (Premium) trong kho
     */
    @Query("SELECT p.name, p.price, (SELECT AVG(p2.price) FROM Product p2 WHERE p2.category.id = p.category.id) as avgCatPrice " +
           "FROM Product p " +
           "WHERE p.price > (SELECT AVG(p3.price) FROM Product p3 WHERE p3.category.id = p.category.id)")
    List<Object[]> findPremiumProductsInCategory();
}