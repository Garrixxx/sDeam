package com.example.sdeam.mapper;

import com.example.sdeam.dto.ProductSearchItemDTO;
import com.example.sdeam.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProductMapper {
                                                //param中的变量名用在xml中，通过“#{keyword}”
    List<ProductSearchItemDTO> searchByKeyword(@Param("keyword")String keyword);
}
