package com.example.sdeam.mapper;

import com.example.sdeam.dto.ProductSearchItemDTO;
import com.example.sdeam.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface ProductMapper {
    //用来查询指定条件的商品，返回指定页的数据
                                            //param中的变量名用在xml中，通过“#{keyword}”
    List<ProductSearchItemDTO> searchProducts(@Param("keyword")String keyword,
                                              @Param("maxPrice")BigDecimal maxPrice,
                                              @Param("minPrice")BigDecimal minPrice,
                                              @Param("tagIds")List<Integer> tagIds,
                                              @Param("sort")String sort,
                                              @Param("pageSize")Integer pageSize,
                                              @Param("offset") Long offset);
    //返回一共有多少商品符合条件
    Long countProducts(@Param("keyword")String keyword,
                       @Param("maxPrice")BigDecimal maxPrice,
                       @Param("minPrice")BigDecimal minPrice,
                       @Param("tagIds")List<Integer> tagIds);
}
