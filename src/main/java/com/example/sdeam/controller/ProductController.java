package com.example.sdeam.controller;

import com.example.sdeam.dto.ProductDetailDTO;
import com.example.sdeam.dto.ProductSearchItemDTO;
import com.example.sdeam.dto.ProductSearchResultDTO;
import com.example.sdeam.dto.StoreHomeDTO;
import com.example.sdeam.entity.Tag;
import com.example.sdeam.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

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
    public ProductSearchResultDTO searchItem(@RequestParam(value = "keyword",required = false) String keyword,
                                             @RequestParam(value = "maxPrice",required = false)BigDecimal maxPrice,
                                             @RequestParam(value = "minPrice",required = false)BigDecimal minPrice,
                                             @RequestParam(value = "tagIds",required = false)List<Integer> tagIds,
                                             @RequestParam(value = "sort",required = false)String sort,
                                             @RequestParam(value = "page",required = false)Integer page,
                                             @RequestParam(value = "pageSize",required = false)Integer pageSize)
    {
        return productService.searchItem(keyword,maxPrice,minPrice,tagIds,sort,page,pageSize);
    }

    @GetMapping("/products/{productId}")
    public ProductDetailDTO getProductDetail(@PathVariable("productId")Integer productId)
    {
        return productService.getProductDetail(productId);
    }

    @GetMapping("/home")
    public StoreHomeDTO getStoreHome()
    {
        return productService.getStoreHome();
    }
}
