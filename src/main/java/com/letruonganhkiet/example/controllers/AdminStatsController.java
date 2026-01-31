package com.letruonganhkiet.example.controllers;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.letruonganhkiet.example.repository.OrderRepository;
import com.letruonganhkiet.example.repository.UserRepository;
import com.letruonganhkiet.example.repository.ProductRepository;

@RestController
@RequestMapping("/api/stats")
@CrossOrigin(origins = "*") // Hỗ trợ gọi từ React
public class AdminStatsController {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository; // Nếu bạn muốn thống kê khách hàng

    @GetMapping("/dashboard-summary")
    public ResponseEntity<?> getDashboardSummary() {
        Map<String, Object> stats = new HashMap<>();

        try {
            // 1. Các con số tổng quát (Cards)
            stats.put("totalOrders", orderRepository.count());
            stats.put("totalRevenue", orderRepository.calculateTotalRevenue());
            stats.put("totalCustomers", userRepository.count());

            // 2. Dữ liệu biểu đồ tròn: Trạng thái đơn hàng
            List<Object[]> statusData = orderRepository.countOrdersByStatus();
            Map<String, Long> statusMap = new HashMap<>();
            for (Object[] obj : statusData) {
                statusMap.put(obj[0].toString(), (Long) obj[1]);
            }
            stats.put("statusDistribution", statusMap);

            // 3. Dữ liệu biểu đồ cột: Doanh thu 12 tháng
            List<Object[]> monthlyData = orderRepository.getMonthlyRevenue();
            // Khởi tạo mảng 12 tháng với giá trị 0
            BigDecimal[] monthlyRevenue = new BigDecimal[12];
            Arrays.fill(monthlyRevenue, BigDecimal.ZERO);
            for (Object[] obj : monthlyData) {
                int monthIndex = (int) obj[0] - 1; // Month 1 -> Index 0
                monthlyRevenue[monthIndex] = (BigDecimal) obj[1];
            }
            stats.put("monthlyRevenue", monthlyRevenue);

            // 4. Danh sách Top 5 sản phẩm bán chạy
            List<Object[]> topProducts = orderRepository.getTopSellingProducts(PageRequest.of(0, 5));
            List<Map<String, Object>> topProductsList = new ArrayList<>();
            for (Object[] obj : topProducts) {
                Map<String, Object> p = new HashMap<>();
                p.put("name", obj[0]);
                p.put("quantity", obj[1]);
                topProductsList.add(p);
            }
            stats.put("topSellingProducts", topProductsList);

            // 5. Thống kê sản phẩm sắp hết hàng
            stats.put("lowStockCount", productRepository.findLowStockProducts().size());

            // 6. Doanh thu theo danh mục (Biểu đồ tròn thứ 2)
            List<Object[]> categoryData = productRepository.getRevenueByCategory();
            Map<String, BigDecimal> categoryMap = new HashMap<>();
            for (Object[] obj : categoryData) {
                categoryMap.put(obj[0].toString(), (BigDecimal) obj[1]);
            }
            stats.put("categoryRevenue", categoryMap);

            // 7. Top khách hàng thân thiết
            List<Object[]> topSpenders = userRepository.getTopSpenders(PageRequest.of(0, 5));
            System.out.println("Size khách hàng: " + topSpenders.size()); // Kiểm tra xem có data không
            stats.put("topCustomers", topSpenders);

            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Lỗi: " + e.getMessage());
        }
    }
}