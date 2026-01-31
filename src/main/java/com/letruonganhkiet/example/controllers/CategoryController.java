package com.letruonganhkiet.example.controllers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.letruonganhkiet.example.entity.Category;
import com.letruonganhkiet.example.security.services.CategoryService;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;

    // Đường dẫn lưu ảnh (Bạn có thể đổi sang "D:/images/category/" nếu muốn lưu ổ D)
    private final String UPLOAD_DIR = "src/main/resources/static/img/category/";

    // 👤 PUBLIC: USER/EMPLOYEE/ADMIN xem danh mục
    @GetMapping
    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN')")
    public List<Category> getAll() {
        return categoryService.getAll();
    }

    // 👤 PUBLIC: USER/EMPLOYEE/ADMIN xem chi tiết danh mục
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN')")
    public Category getById(@PathVariable Long id) {
        return categoryService.findById(id);
    }

    // 👨‍💼 EMPLOYEE/ADMIN: Thêm danh mục mới
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN')")
    public Category create(
            @RequestParam("name") String name,
            @RequestParam("description") String description,
            @RequestParam(value = "image", required = false) MultipartFile imageFile
    ) throws IOException {

        String storedPath = null; // Biến lưu đường dẫn ảnh vào DB

        // 1. Xử lý lưu file ảnh
        if (imageFile != null && !imageFile.isEmpty()) {
            // Tạo tên file duy nhất: thời_gian_hiện_tại + tên_gốc (ví dụ: 1700123_rose.jpg)
            String fileName = System.currentTimeMillis() + "_" + imageFile.getOriginalFilename();
            
            // Tạo thư mục nếu chưa có
            Path uploadPath = Paths.get(UPLOAD_DIR);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // Lưu file vật lý
            Path filePath = uploadPath.resolve(fileName);
            Files.copy(imageFile.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            // Gán đường dẫn để lưu DB (Frontend sẽ gọi theo đường dẫn này)
            storedPath = "/img/category/" + fileName;
        }

        // 2. Tạo đối tượng Category từ dữ liệu nhận được
        // Lưu ý: Dùng Builder hoặc Constructor đều được. Ở đây dùng Setter cho đơn giản.
        Category category = new Category();
        category.setName(name);
        category.setDescription(description);
        
        // QUAN TRỌNG: Hàm này khớp với biến "private String imageUrl" trong Entity của bạn
        category.setImageUrl(storedPath); 

        // 3. Lưu vào DB
        return categoryService.create(category);
    }

    // --- HÀM UPDATE (Cũng cần sửa nếu muốn update có ảnh) ---
// Hiện tại để đơn giản giữ nguyên @RequestBody nếu chỉ sửa text
// Sửa lại hàm Update để nhận FormData (giống hệt hàm Create nhưng có thêm Logic giữ ảnh cũ)
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN')")
    public Category update(
            @PathVariable Long id,
            @RequestParam("name") String name,
            @RequestParam("description") String description,
            @RequestParam(value = "image", required = false) MultipartFile imageFile
    ) throws IOException {
        
        // 1. Tìm danh mục cũ
        Category existingCategory = categoryService.findById(id);
        if (existingCategory == null) {
            throw new RuntimeException("Không tìm thấy Category ID: " + id);
        }

        // 2. Cập nhật thông tin text
        existingCategory.setName(name);
        existingCategory.setDescription(description);

        // 3. Xử lý ảnh: Chỉ cập nhật nếu người dùng upload ảnh MỚI
        if (imageFile != null && !imageFile.isEmpty()) {
            String fileName = System.currentTimeMillis() + "_" + imageFile.getOriginalFilename();
            Path uploadPath = Paths.get(UPLOAD_DIR);
            
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            Path filePath = uploadPath.resolve(fileName);
            Files.copy(imageFile.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            
            // Cập nhật đường dẫn ảnh mới
            existingCategory.setImageUrl("/img/category/" + fileName);
        }
        // Nếu imageFile == null, nghĩa là người dùng giữ nguyên ảnh cũ -> Không làm gì cả

        // 4. Lưu vào DB
        // Lưu ý: categoryService.update cần nhận vào Object Category đã set giá trị mới
        // Bạn có thể cần sửa Service để gọi repository.save(existingCategory)
        return categoryService.create(existingCategory); // Hoặc gọi update tùy Service của bạn viết
    }

    // 🔴 ADMIN ONLY: Xóa danh mục
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        categoryService.delete(id);
    }
}