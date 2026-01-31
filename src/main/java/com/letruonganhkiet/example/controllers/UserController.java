package com.letruonganhkiet.example.controllers;

import com.letruonganhkiet.example.model.User;
import com.letruonganhkiet.example.payload.response.MessageResponse;
import com.letruonganhkiet.example.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// --- CÁC IMPORT MỚI ĐƯỢC THÊM VÀO ---
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
// -------------------------------------

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserRepository userRepository;

    // 👑 ADMIN ONLY: Xem danh sách tất cả user
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userRepository.findAll());
    }

    // 👨‍💼 EMPLOYEE/ADMIN: Xem user còn hoạt động
    @GetMapping("/active")
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN')")
    public ResponseEntity<List<User>> getActiveUsers() {
        return ResponseEntity.ok(userRepository.findByIsActiveTrue());
    }

    // 🔍 TÌM KIẾM USER
    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN')")
    public ResponseEntity<List<User>> searchUsers(@RequestParam("keyword") String keyword) {
        return ResponseEntity.ok(userRepository.searchUsers(keyword));
    }

    // 👤 LẤY USER THEO ID
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN')")
    public ResponseEntity<?> getUserById(@PathVariable Long id) {
        Optional<User> user = userRepository.findById(id);
        if (user.isPresent()) {
            return ResponseEntity.ok(user.get());
        } else {
            return ResponseEntity.badRequest().body(new MessageResponse("❌ User not found"));
        }
    }

    // ✏️ CẬP NHẬT THÔNG TIN USER
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN')")
    public ResponseEntity<?> updateUser(@PathVariable Long id, @RequestBody User userDetails) {
        Optional<User> userData = userRepository.findById(id);
        if (userData.isEmpty()) {
            return ResponseEntity.badRequest().body(new MessageResponse("❌ User not found"));
        }

        User user = userData.get();
        user.setFullName(userDetails.getFullName());
        user.setEmail(userDetails.getEmail());
        user.setPhone(userDetails.getPhone());
        
        // Chỉ cập nhật ảnh nếu userDetails gửi lên có dữ liệu (tránh ghi đè null)
        if (userDetails.getImageUrl() != null) user.setImageUrl(userDetails.getImageUrl());
        
        user.setGender(userDetails.getGender());    
        user.setAddress(userDetails.getAddress());
        user.setIsActive(userDetails.getIsActive());
        
        userRepository.save(user);

        return ResponseEntity.ok(new MessageResponse("✅ User updated successfully"));
    }

    // 🗑️ XÓA USER
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        if (!userRepository.existsById(id)) {
            return ResponseEntity.badRequest().body(new MessageResponse("❌ User not found"));
        }
        userRepository.deleteById(id);
        return ResponseEntity.ok(new MessageResponse("🗑️ User deleted successfully"));
    }

    // 🔓 KHÓA / MỞ KHÓA TÀI KHOẢN
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN')")
    public ResponseEntity<?> updateUserStatus(@PathVariable Long id, @RequestParam boolean status) {
        int result = userRepository.updateUserStatus(id, status);
        return result > 0
                ? ResponseEntity.ok(new MessageResponse("✅ User status updated"))
                : ResponseEntity.badRequest().body(new MessageResponse("❌ Failed to update user status"));
    }

    // 📸 UPLOAD ẢNH ĐẠI DIỆN (CŨ - GIỮ NGUYÊN)
    @PostMapping("/{id}/upload")
    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN')")
    public ResponseEntity<?> uploadImage(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(new MessageResponse("❌ File is empty"));
        }

        try {
            // 1. Lấy đường dẫn gốc của dự án (Project Root)
            String projectPath = System.getProperty("user.dir");
            
            // 2. Tạo thư mục uploads/users nếu chưa có
            String uploadDir = projectPath + File.separator + "uploads" + File.separator + "users";
            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // 3. Tạo tên file duy nhất (UUID)
            String fileName = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
            File destination = new File(uploadDir + File.separator + fileName);

            // 4. Lưu file vào ổ cứng
            file.transferTo(destination);

            // 5. Tạo URL để lưu vào DB (http://localhost:8080/uploads/users/ten_file.jpg)
            // Lưu ý: Port 8080 phải khớp với server.port trong application.properties
            String fileUrl = ServletUriComponentsBuilder.fromCurrentContextPath()
                    .path("/uploads/users/")
                    .path(fileName)
                    .toUriString();

            // 6. Cập nhật vào Database
            userRepository.updateUserImage(id, fileUrl);

            return ResponseEntity.ok(new MessageResponse("✅ Image uploaded successfully: " + fileUrl));

        } catch (IOException e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(new MessageResponse("❌ IO Error: " + e.getMessage()));
        }
    }

    // ==================================================================================
    // 👇👇👇 HÀM MỚI ĐƯỢC THÊM VÀO (DÙNG CHO REACT) 👇👇👇
    // API: POST /api/users/{id}/avatar
    // ==================================================================================
    @PostMapping("/{id}/avatar")
    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN')")
    public ResponseEntity<?> uploadAvatar(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        try {
            // 1. Kiểm tra User có tồn tại không
            Optional<User> userOptional = userRepository.findById(id);
            if (userOptional.isEmpty()) {
                return ResponseEntity.badRequest().body(new MessageResponse("❌ User not found"));
            }
            User user = userOptional.get();

            // 2. Tạo đường dẫn lưu file (Dùng thư viện java.nio mới hơn, ổn định hơn)
            Path uploadPath = Paths.get("uploads");
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            // 3. Xử lý tên file (Thêm UUID để tránh trùng)
            String fileName = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
            Path targetLocation = uploadPath.resolve(fileName);

            // 4. Lưu file (Ghi đè nếu trùng)
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);

            // 5. Tạo URL tương đối (để React tự nối với localhost:8080)
            String fileUrl = "/uploads/users/" + fileName;
            
            // Cập nhật vào đối tượng User và lưu xuống DB
            user.setImageUrl(fileUrl);
            userRepository.save(user);

            // 6. Trả về JSON đúng chuẩn React đang chờ
            Map<String, String> response = new HashMap<>();
            response.put("imageUrl", fileUrl);
            response.put("message", "Upload thành công");

            return ResponseEntity.ok(response);

        } catch (IOException ex) {
            return ResponseEntity.badRequest().body(new MessageResponse("❌ Lỗi upload: " + ex.getMessage()));
        }
    }
}