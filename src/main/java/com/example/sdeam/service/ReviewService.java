package com.example.sdeam.service;

import com.example.sdeam.dto.*;
import com.example.sdeam.entity.Review;
import com.example.sdeam.mapper.ReviewMapper;
import com.example.sdeam.mapper.UserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;

@Service
public class ReviewService {
    private final ReviewMapper mapper;
    private final UserMapper users;

    public ReviewService(ReviewMapper mapper, UserMapper users) {
        this.mapper = mapper;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public ReviewPageDTO list(Integer productId, Boolean recommended, String sort, Integer page, Integer pageSize) {
        requireProduct(productId);
        if (sort == null || sort.isBlank()) sort = "newest";
        if (!sort.equals("newest") && !sort.equals("oldest")) fail(HttpStatus.BAD_REQUEST, "排序仅支持 newest 或 oldest");
        int p = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        long total = mapper.count(productId, recommended);
        ReviewPageDTO result = new ReviewPageDTO();
        result.setItems(mapper.list(productId, recommended, sort, size, (p - 1L) * size));
        result.setTotal(total); result.setPage(p); result.setPageSize(size);
        result.setTotalPages(total / size + (total % size == 0 ? 0 : 1));
        return result;
    }

    // 操作者只由受信的认证适配层传入，绝不绑定请求中的 userId。
    @Transactional(readOnly = true)
    public MyReviewDTO mine(Integer userId, Integer productId) {
        requireUser(userId); requireProduct(productId);
        ReviewDTO review = mapper.findMine(userId, productId);
        boolean owns = mapper.ownsProduct(userId, productId);
        MyReviewDTO result = new MyReviewDTO();
        result.setReview(review); result.setOwnsProduct(owns);
        result.setCanCreate(owns && review == null); result.setCanUpdate(owns && review != null);
        result.setCanDelete(review != null);
        return result;
    }

    @Transactional
    public ReviewDTO create(Integer userId, ReviewRequest request) {
        requireUser(userId);
        String content = validate(request);
        // 与退款统一为用户主键 → 拥有记录，避免插入评论时的用户外键检查反向等待。
        users.lockById(userId);
        requireProduct(request.getProductId());
        requireOwnership(userId, request.getProductId());
        Review review = new Review();
        review.setUserId(userId); review.setProductId(request.getProductId());
        review.setRecommended(request.getRecommended()); review.setContent(content);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        review.setCreatedAt(now); review.setUpdatedAt(now);
        try { mapper.insert(review); }
        catch (DuplicateKeyException ex) { fail(HttpStatus.CONFLICT, "已评价该商品，请修改已有评价"); }
        return mapper.findById(review.getReviewId());
    }

    @Transactional
    public ReviewDTO update(Integer userId, Integer reviewId, ReviewRequest request) {
        requireUser(userId);
        String content = validate(request);
        // 与退款统一为用户主键 → 拥有记录，避免插入评论时的用户外键检查反向等待。
        users.lockById(userId);
        ReviewDTO old = requireAuthor(userId, reviewId);
        requireProduct(old.getProductId());
        requireOwnership(userId, old.getProductId());
        Review review = new Review();
        review.setReviewId(reviewId); review.setUserId(userId);
        review.setRecommended(request.getRecommended()); review.setContent(content);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        review.setUpdatedAt(now.isBefore(old.getCreatedAt()) ? old.getCreatedAt() : now);
        if (mapper.update(review) == 0) fail(HttpStatus.NOT_FOUND, "评论不存在");
        return mapper.findById(reviewId);
    }

    @Transactional
    public void delete(Integer userId, Integer reviewId) {
        requireUser(userId); requireAuthor(userId, reviewId);
        if (mapper.delete(reviewId, userId) == 0) fail(HttpStatus.NOT_FOUND, "评论不存在");
    }

    private ReviewDTO requireAuthor(Integer userId, Integer reviewId) {
        requireId(reviewId, "评论ID");
        ReviewDTO review = mapper.findById(reviewId);
        if (review == null) fail(HttpStatus.NOT_FOUND, "评论不存在");
        if (!userId.equals(review.getUserId())) fail(HttpStatus.FORBIDDEN, "只能操作自己的评论");
        return review;
    }
    private void requireOwnership(Integer userId, Integer productId) {
        if (mapper.lockOwnership(userId, productId) == null) fail(HttpStatus.FORBIDDEN, "尚未拥有该商品");
    }
    private void requireProduct(Integer productId) {
        requireId(productId, "商品ID");
        if (!mapper.productExists(productId)) fail(HttpStatus.NOT_FOUND, "商品不存在");
    }
    private void requireUser(Integer userId) {
        if (userId == null || userId <= 0) fail(HttpStatus.UNAUTHORIZED, "请先登录");
    }
    private void requireId(Integer id, String name) {
        if (id == null || id <= 0) fail(HttpStatus.BAD_REQUEST, name + "不合法");
    }
    private String validate(ReviewRequest request) {
        if (request == null || request.getRecommended() == null) fail(HttpStatus.BAD_REQUEST, "必须选择是否推荐");
        String content = request.getContent() == null ? "" : request.getContent().strip();
        int length = content.codePointCount(0, content.length());
        if (length < 1 || length > 2000) fail(HttpStatus.BAD_REQUEST, "评论正文长度须为1～2000个字符");
        return content;
    }
    private void fail(HttpStatus status, String reason) { throw new ResponseStatusException(status, reason); }
}
