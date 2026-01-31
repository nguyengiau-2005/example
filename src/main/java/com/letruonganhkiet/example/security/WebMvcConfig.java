package com.letruonganhkiet.example.security;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 1. Đối với ảnh nằm TRONG src/main/resources/static/img
        // Dùng "classpath:" thay vì "file:" để khi đóng gói JAR vẫn chạy được
        registry.addResourceHandler("/img/**")
                .addResourceLocations("classpath:/static/img/");

        // 2. Đối với ảnh nằm NGOÀI code (thư mục uploads ở gốc project)
        // Lấy đường dẫn tuyệt đối để tránh lỗi sai thư mục thực thi
        String uploadPath = System.getProperty("user.dir") + "/uploads/";
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadPath);
    }
}