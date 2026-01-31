package com.letruonganhkiet.example.controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.letruonganhkiet.example.entity.Order;
import com.letruonganhkiet.example.entity.enums.OrderStatus;
import com.letruonganhkiet.example.payload.response.MessageResponse;
import com.letruonganhkiet.example.security.services.OrderService;
import com.letruonganhkiet.example.repository.OrderRepository;

@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = "http://localhost:5173") // <--- QUAN TRỌNG: Thêm dòng này mới kéo được dữ liệu
public class OrderController {

    @Autowired
    private OrderService orderService;
    @Autowired
    private OrderRepository orderRepository;

    // 📋 ADMIN: Xem tất cả đơn hàng
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<Order> getAll() {
        return orderService.getAll();
    }

    // 👤 USER: Xem đơn hàng của chính mình
    // React gọi API này: /api/orders/users/{userId}
    @GetMapping("/users/{userId}")
    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN')")
    public ResponseEntity<?> getOrdersByUser(@PathVariable Long userId) {
        try {
            // Service trả về List<Order>, React sẽ nhận được mảng JSON []
            List<Order> orders = orderService.getOrdersByUserId(userId);
            return ResponseEntity.ok(orders);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error fetching orders: " + e.getMessage());
        }
    }

    // 👤 Xem chi tiết 1 đơn hàng
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN')")
    public ResponseEntity<?> getById(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(orderService.findById(id));
        } catch (Exception e) {
            return ResponseEntity.status(404).body("Order not found: " + e.getMessage());
        }
    }

    // ... (Các hàm POST, PUT, DELETE giữ nguyên như cũ)

    @PostMapping
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN')")
    public ResponseEntity<?> create(@RequestBody Order order) {
        try {
            return ResponseEntity.ok(orderService.create(order));
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error creating order: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN')")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Order order) {
        try {
            return ResponseEntity.ok(orderService.update(id, order));
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error updating order: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        try {
            orderService.delete(id);
            return ResponseEntity.ok("Order deleted successfully");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error deleting order: " + e.getMessage());
        }
    }

    // ========================================================================
    // 👇 API MỚI: Cập nhật riêng trạng thái đơn hàng
    // URL: PUT /api/orders/{id}/status?status=CONFIRMED
    // ========================================================================
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('MODERATOR', 'ADMIN', 'EMPLOYEE')") // Hoặc role phù hợp
    public ResponseEntity<?> updateOrderStatus(@PathVariable Long id, @RequestParam("status") String statusStr) {
        try {
            // 1. Tìm đơn hàng
            Order order = orderRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy đơn hàng ID: " + id));

            // 2. Chuyển String (ví dụ "CONFIRMED") thành Enum (CONFIRMED)
            // Lưu ý: OrderStatus là tên Enum trong project của bạn
            OrderStatus newStatus = OrderStatus.valueOf(statusStr);

            // 3. Cập nhật và lưu
            order.setStatus(newStatus);
            orderRepository.save(order);

            return ResponseEntity.ok(new MessageResponse("✅ Cập nhật trạng thái thành công!"));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new MessageResponse("❌ Trạng thái không hợp lệ: " + statusStr));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(new MessageResponse("❌ Lỗi server: " + e.getMessage()));
        }
    }
}