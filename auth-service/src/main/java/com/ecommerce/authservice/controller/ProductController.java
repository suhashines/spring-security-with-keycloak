package com.ecommerce.authservice.controller;


import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    @GetMapping
    @PreAuthorize("hasAnyRole('product-admin','product-manager','product-customer')")
    public String getProducts() {
        return "Here are all the products";
    }

    @PostMapping
    @PreAuthorize("hasRole('product-admin')")
    public String addProducts(){
        return "Product added successfully";
    }

    @PutMapping
    @PreAuthorize("hasAnyRole('product-admin','product-manager')")
    public String updateProducts(){
        return "Product updated successfully";
    }
}
