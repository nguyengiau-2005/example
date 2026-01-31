package com.letruonganhkiet.example.controllers.assembler;

import com.letruonganhkiet.example.controllers.ProductController;
import com.letruonganhkiet.example.entity.Product;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

// Import tĩnh để dùng linkTo, methodOn ngắn gọn
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.*;

@Component
public class ProductModelAssembler implements RepresentationModelAssembler<Product, EntityModel<Product>> {

    @Override
    public EntityModel<Product> toModel(Product product) {
        return EntityModel.of(product,
                // Link tới chính sản phẩm này (Self)
                linkTo(methodOn(ProductController.class).getById(product.getId())).withSelfRel(),
                // Link quay về danh sách sản phẩm
                linkTo(methodOn(ProductController.class).getAll()).withRel("products"));
    }
}