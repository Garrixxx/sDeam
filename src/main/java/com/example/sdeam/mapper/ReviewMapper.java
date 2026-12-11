package com.example.sdeam.mapper;

import com.example.sdeam.dto.ReviewDTO;
import com.example.sdeam.entity.Review;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface ReviewMapper {
    boolean productExists(Integer productId);
    boolean ownsProduct(@Param("userId") Integer userId, @Param("productId") Integer productId);
    Integer lockOwnership(@Param("userId") Integer userId, @Param("productId") Integer productId);
    ReviewDTO findById(Integer reviewId);
    ReviewDTO findMine(@Param("userId") Integer userId, @Param("productId") Integer productId);
    long count(@Param("productId") Integer productId, @Param("recommended") Boolean recommended);
    List<ReviewDTO> list(@Param("productId") Integer productId, @Param("recommended") Boolean recommended,
                         @Param("sort") String sort, @Param("limit") int limit, @Param("offset") long offset);
    int insert(Review review);
    int update(Review review);
    int delete(@Param("reviewId") Integer reviewId, @Param("userId") Integer userId);
}
