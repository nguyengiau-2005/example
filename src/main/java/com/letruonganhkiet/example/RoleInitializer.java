package com.letruonganhkiet.example;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.letruonganhkiet.example.model.ERole;
import com.letruonganhkiet.example.model.Role;
import com.letruonganhkiet.example.repository.RoleRepository;

@Component
public class RoleInitializer implements CommandLineRunner {

    @Autowired
    private RoleRepository roleRepository;

    @Override
    public void run(String... args) throws Exception {
        // Kiểm tra và tạo các role nếu chưa tồn tại
        if (roleRepository.findByName(ERole.ROLE_USER).isEmpty()) {
            roleRepository.save(new Role(ERole.ROLE_USER));
        }
        if (roleRepository.findByName(ERole.ROLE_EMPLOYEE).isEmpty()) {
            roleRepository.save(new Role(ERole.ROLE_EMPLOYEE));
        }
        if (roleRepository.findByName(ERole.ROLE_ADMIN).isEmpty()) {
            roleRepository.save(new Role(ERole.ROLE_ADMIN));
        }
        if (roleRepository.findByName(ERole.ROLE_EMPLOYEE).isEmpty()) {
            roleRepository.save(new Role(ERole.ROLE_EMPLOYEE));
        }
    }
}