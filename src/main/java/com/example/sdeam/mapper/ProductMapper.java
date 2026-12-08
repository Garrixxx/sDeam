package com.example.sdeam.mapper;

import com.example.sdeam.entity.Product;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ProductMapper {
    List<Product> getAllProduct();
}
