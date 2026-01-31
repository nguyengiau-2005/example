package com.letruonganhkiet.example.controllers;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.letruonganhkiet.example.entity.Category;
import com.letruonganhkiet.example.entity.Product;
import com.letruonganhkiet.example.security.services.ProductService;
import com.letruonganhkiet.example.security.services.CategoryService;
import com.letruonganhkiet.example.controllers.assembler.ProductModelAssembler;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private ProductModelAssembler assembler; // Tiêm assembler để chuyển đổi dữ liệu

    private final String UPLOAD_DIR = "src/main/resources/static/img/shop/";

    // 1. Lấy tất cả sản phẩm (Trả về CollectionModel)
    @GetMapping
    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN')")
    public CollectionModel<EntityModel<Product>> getAll() {
        List<EntityModel<Product>> products = productService.getAll().stream()
                .map(assembler::toModel)
                .collect(Collectors.toList());

        return CollectionModel.of(products, 
                linkTo(methodOn(ProductController.class).getAll()).withSelfRel());
    }

    // 2. Lấy chi tiết 1 sản phẩm (Trả về EntityModel)
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('USER','MODERATOR','ADMIN')")
    public EntityModel<Product> getById(@PathVariable Long id) {
        Product product = productService.findById(id);
        if (product == null) throw new RuntimeException("Không tìm thấy sản phẩm ID: " + id);
        
        return assembler.toModel(product);
    }

    // 3. Thêm sản phẩm mới (Trả về ResponseEntity có kèm link Location)
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN')")
    public ResponseEntity<?> create(
            @RequestParam("name") String name,
            @RequestParam("description") String description,
            @RequestParam("price") BigDecimal price,
            @RequestParam("stockQuantity") Integer stockQuantity,
            @RequestParam("categoryId") Long categoryId,
            @RequestParam(value = "image", required = false) MultipartFile imageFile
    ) throws IOException {

        String imageUrl = null;
        if (imageFile != null && !imageFile.isEmpty()) {
            String fileName = System.currentTimeMillis() + "_" + imageFile.getOriginalFilename();
            Path uploadPath = Paths.get(UPLOAD_DIR);
            if (!Files.exists(uploadPath)) Files.createDirectories(uploadPath);
            Path filePath = uploadPath.resolve(fileName);
            Files.copy(imageFile.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            imageUrl = "/img/shop/" + fileName;
        }

        Category category = categoryService.findById(categoryId);
        if (category == null) throw new RuntimeException("Category not found: " + categoryId);

        Product product = new Product();
        product.setName(name);
        product.setDescription(description);
        product.setPrice(price);
        product.setStockQuantity(stockQuantity);
        product.setCategory(category);
        product.setImageUrl(imageUrl);
        product.setIsActive(true);

        EntityModel<Product> entityModel = assembler.toModel(productService.create(product));

        return ResponseEntity
                .created(entityModel.getRequiredLink(IanaLinkRelations.SELF).toUri())
                .body(entityModel);
    }

    // 4. Cập nhật sản phẩm
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('MODERATOR','ADMIN')")
    public ResponseEntity<?> update(
            @PathVariable Long id,
            @RequestParam("name") String name,
            @RequestParam("description") String description,
            @RequestParam("price") BigDecimal price,
            @RequestParam("stockQuantity") Integer stockQuantity,
            @RequestParam("categoryId") Long categoryId,
            @RequestParam(value = "image", required = false) MultipartFile imageFile
    ) throws IOException {

        Product existingProduct = productService.findById(id);
        if (existingProduct == null) throw new RuntimeException("Product not found");

        existingProduct.setName(name);
        existingProduct.setDescription(description);
        existingProduct.setPrice(price);
        existingProduct.setStockQuantity(stockQuantity);

        Category category = categoryService.findById(categoryId);
        if (category != null) existingProduct.setCategory(category);

        if (imageFile != null && !imageFile.isEmpty()) {
            String fileName = System.currentTimeMillis() + "_" + imageFile.getOriginalFilename();
            Path filePath = Paths.get(UPLOAD_DIR).resolve(fileName);
            Files.copy(imageFile.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            existingProduct.setImageUrl("/img/shop/" + fileName);
        }

        EntityModel<Product> entityModel = assembler.toModel(productService.create(existingProduct));

        return ResponseEntity.ok(entityModel);
    }

    // 5. Xóa sản phẩm
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }
}