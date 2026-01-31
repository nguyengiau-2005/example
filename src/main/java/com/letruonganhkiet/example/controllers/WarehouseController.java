package com.letruonganhkiet.example.controllers;

import com.letruonganhkiet.example.entity.Product;
import com.letruonganhkiet.example.entity.WarehouseHistory;
import com.letruonganhkiet.example.repository.ProductRepository;
import com.letruonganhkiet.example.repository.WarehouseHistoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/warehouse")
public class WarehouseController {

    @Autowired private ProductRepository productRepository;
    @Autowired private WarehouseHistoryRepository historyRepository;

    // 👨‍💼 EMPLOYEE/ADMIN: Xem lịch sử kho
    @GetMapping("/history")
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN')")
    public List<WarehouseHistory> getHistory() {
        return historyRepository.findAllByOrderByCreatedAtDesc();
    }

    // 👨‍💼 EMPLOYEE/ADMIN: Nhập/Xuất hàng từ kho
    @PostMapping("/transaction")
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN')")
    public ResponseEntity<?> transaction(
            @RequestParam Long productId,
            @RequestParam Integer quantity, // Số lượng giao dịch
            @RequestParam String type, // "IMPORT" hoặc "EXPORT"
            @RequestParam String note
    ) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy sản phẩm"));

        int currentStock = product.getStockQuantity();

        if (type.equals("IMPORT")) {
            // Nhập: Cộng thêm
            product.setStockQuantity(currentStock + quantity);
        } else if (type.equals("EXPORT")) {
            // Xuất: Trừ đi (Phải kiểm tra xem đủ hàng không)
            if (currentStock < quantity) {
                return ResponseEntity.badRequest().body("Kho không đủ hàng để xuất!");
            }
            product.setStockQuantity(currentStock - quantity);
        } else {
            return ResponseEntity.badRequest().body("Loại giao dịch không hợp lệ");
        }

        // 1. Lưu sản phẩm với số lượng mới
        productRepository.save(product);

        // 2. Lưu lịch sử
        WarehouseHistory history = new WarehouseHistory();
        history.setProduct(product);
        history.setQuantity(quantity);
        history.setType(WarehouseHistory.Type.valueOf(type));
        history.setNote(note);
        historyRepository.save(history);

        return ResponseEntity.ok("Giao dịch thành công");
    }
}