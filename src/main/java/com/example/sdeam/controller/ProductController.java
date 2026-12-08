package com.example.sdeam.controller;

import com.example.sdeam.dto.ProductSearchItemDTO;
import com.example.sdeam.entity.Tag;
import com.example.sdeam.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/store") //公共路径
public class ProductController {
    @Autowired
    private ProductService productService;

    @GetMapping("/tags")
    public List<Tag> getAllTags()
    {
        return productService.getAllTags();
    }

    @GetMapping("/search")
    public List<ProductSearchItemDTO> searchItem(@RequestParam("keyword") String keyword)
    {
        return productService.searchItem(keyword);
    }
}
