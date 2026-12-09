package com.example.sdeam.mapper;

import com.example.sdeam.dto.ProductSearchItemDTO;
import com.example.sdeam.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface ProductMapper {
                                                //param中的变量名用在xml中，通过“#{keyword}”
    List<ProductSearchItemDTO> searchProducts(@Param("keyword")String keyword,
                                              @Param("maxPrice")BigDecimal maxPrice,
                                              @Param("minPrice")BigDecimal minPrice,
                                              @Param("tagIds")List<Integer> tagIds,
                                              @Param("sort")String sort);
}
