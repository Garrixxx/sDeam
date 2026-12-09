package com.example.sdeam.controller;

import com.example.sdeam.dto.ProductSearchItemDTO;
import com.example.sdeam.entity.Tag;
import com.example.sdeam.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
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

    @GetMapping("/search")                                                  //false表示非必填
    public List<ProductSearchItemDTO> searchItem(@RequestParam(value = "keyword",required = false) String keyword,
                                                 @RequestParam(value = "maxPrice",required = false)BigDecimal maxPrice,
                                                 @RequestParam(value = "minPrice",required = false)BigDecimal minPrice,
                                                 @RequestParam(value = "tagIds",required = false)List<Integer> tagIds,
                                                 @RequestParam(value = "sort",required = false)String sort)
    {
        return productService.searchItem(keyword,maxPrice,minPrice,tagIds,sort);
    }
}
