package com.letruonganhkiet.example;

import com.letruonganhkiet.example.controllers.ProductController;
import com.letruonganhkiet.example.entity.Category;
import com.letruonganhkiet.example.entity.Product;
import com.letruonganhkiet.example.security.services.CategoryService;
import com.letruonganhkiet.example.security.services.ProductService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
public class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    @MockBean
    private CategoryService categoryService;

    // Đường dẫn giống hệt trong Controller của bạn
    private final String UPLOAD_DIR = "src/main/resources/static/img/shop/";

    private Product product1;
    private Category category1;

    @BeforeEach
    void setUp() {
        // Mock dữ liệu
        category1 = new Category();
        category1.setId(1L);
        category1.setName("Quần áo");

        product1 = new Product();
        product1.setId(1L);
        product1.setName("Áo Thun");
        product1.setDescription("Áo thun cotton");
        product1.setPrice(new BigDecimal("150000"));
        product1.setStockQuantity(50);
        product1.setCategory(category1);
        product1.setImageUrl("/img/shop/aothun.jpg");
    }

    // --- DỌN DẸP FILE RÁC SAU KHI TEST ---
    @AfterEach
    void tearDown() {
        try {
            Path path = Paths.get(UPLOAD_DIR);
            if (Files.exists(path)) {
                try (Stream<Path> files = Files.walk(path)) {
                    files.filter(Files::isRegularFile)
                         .filter(p -> p.getFileName().toString().endsWith("_test-image.jpg") 
                                   || p.getFileName().toString().endsWith("_update-image.jpg"))
                         .forEach(p -> {
                             try { Files.deleteIfExists(p); } catch (IOException e) { e.printStackTrace(); }
                         });
                }
            }
        } catch (IOException e) {
            System.out.println("Không thể dọn dẹp file test: " + e.getMessage());
        }
    }

    // --- TEST 1: LẤY TẤT CẢ SẢN PHẨM ---
    @Test
    @WithMockUser(roles = "USER")
    void testGetAll() throws Exception {
        when(productService.getAll()).thenReturn(Arrays.asList(product1));

        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size()").value(1))
                .andExpect(jsonPath("$[0].name").value("Áo Thun"));
    }

    // --- TEST 2: LẤY CHI TIẾT SẢN PHẨM ---
    @Test
    @WithMockUser(roles = "USER")
    void testGetById() throws Exception {
        when(productService.findById(1L)).thenReturn(product1);

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Áo Thun"))
                .andExpect(jsonPath("$.price").value(150000));
    }

    // --- TEST 3: TẠO SẢN PHẨM (Có upload ảnh) ---
    @Test
    @WithMockUser(roles = "ADMIN")
    void testCreateProduct() throws Exception {
        // Tạo file ảnh giả
        MockMultipartFile imageFile = new MockMultipartFile(
                "image", 
                "test-image.jpg", 
                MediaType.IMAGE_JPEG_VALUE, 
                "anh_test".getBytes()
        );

        when(categoryService.findById(1L)).thenReturn(category1);
        when(productService.create(any(Product.class))).thenReturn(product1);

        mockMvc.perform(multipart("/api/products")
                        .file(imageFile)
                        .param("name", "Áo Thun Mới")
                        .param("description", "Mới nhập")
                        .param("price", "200000")
                        .param("stockQuantity", "10")
                        .param("categoryId", "1")
                        .with(csrf()))
                .andExpect(status().isOk());
    }

    // --- TEST 4: CẬP NHẬT SẢN PHẨM (Dùng PUT multipart) ---
    @Test
    @WithMockUser(roles = "ADMIN")
    void testUpdateProduct() throws Exception {
        MockMultipartFile imageFile = new MockMultipartFile(
                "image", "update-image.jpg", MediaType.IMAGE_JPEG_VALUE, "anh_moi".getBytes()
        );

        when(productService.findById(1L)).thenReturn(product1);
        when(categoryService.findById(1L)).thenReturn(category1);
        when(productService.create(any(Product.class))).thenReturn(product1);

        // Giả lập method PUT thông qua multipart
        mockMvc.perform(multipart("/api/products/{id}", 1L)
                        .file(imageFile)
                        .param("name", "Áo Thun Update")
                        .param("description", "Đã sửa")
                        .param("price", "180000")
                        .param("stockQuantity", "5")
                        .param("categoryId", "1")
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .with(csrf()))
                .andExpect(status().isOk());
    }

    // --- TEST 5: XÓA SẢN PHẨM ---
    @Test
    @WithMockUser(roles = "ADMIN")
    void testDeleteProduct() throws Exception {
        mockMvc.perform(delete("/api/products/1")
                        .with(csrf()))
                .andExpect(status().isOk());
    }
}