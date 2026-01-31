package com.letruonganhkiet.example.controllers;

import com.letruonganhkiet.example.entity.OrderItem;
import com.letruonganhkiet.example.security.services.OrderItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/order-items")
@CrossOrigin(origins = "http://localhost:5173") // 👈 QUAN TRỌNG: Thêm dòng này để React gọi được
public class OrderItemController {

    @Autowired
    private OrderItemService itemService;

    @GetMapping
    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN')")
    public List<OrderItem> getAll() {
        return itemService.getAll();
    }

    // ✅ API MỚI: Lấy danh sách sản phẩm dựa theo ID đơn hàng
    // Frontend sẽ gọi: /api/order-items/order/5 (để lấy chi tiết đơn số 5)
    @GetMapping("/order/{orderId}")
    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN')")
    public ResponseEntity<?> getByOrderId(@PathVariable Long orderId) {
        try {
            List<OrderItem> items = itemService.findByOrderId(orderId);
            return ResponseEntity.ok(items);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error fetching items: " + e.getMessage());
        }
    }

    // ✅ GET chi tiết 1 OrderItem theo ID riêng của nó
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN')")
    public ResponseEntity<?> getById(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(itemService.findById(id));
        } catch (Exception e) {
            return ResponseEntity.status(404).body("OrderItem not found: " + e.getMessage());
        }
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN')")
    public ResponseEntity<?> create(@RequestBody OrderItem item) {
        try {
            return ResponseEntity.ok(itemService.create(item));
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error creating item: " + e.getMessage());
        }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN')")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody OrderItem item) {
        try {
            return ResponseEntity.ok(itemService.update(id, item));
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error updating item: " + e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        try {
            itemService.delete(id);
            return ResponseEntity.ok("Item deleted successfully");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error deleting item: " + e.getMessage());
        }
    }
}