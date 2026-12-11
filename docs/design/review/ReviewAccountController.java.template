package com.example.sdeam.controller;

import com.example.sdeam.dto.*;
import com.example.sdeam.service.ReviewService;
import com.example.sdeam.security.SecurityUtils;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/review")
public class ReviewAccountController {
    private final ReviewService service;
    public ReviewAccountController(ReviewService service) { this.service = service; }
    @GetMapping("/mine")
    public MyReviewDTO mine(@RequestParam("productId") Integer productId) {
        return service.mine(SecurityUtils.getCurrentUserId(), productId);
    }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDTO create(@RequestBody ReviewRequest request) {
        return service.create(SecurityUtils.getCurrentUserId(), request);
    }
    @PutMapping("/{reviewId}")
    public ReviewDTO update(@PathVariable("reviewId") Integer reviewId, @RequestBody ReviewRequest request) {
        return service.update(SecurityUtils.getCurrentUserId(), reviewId, request);
    }
    @DeleteMapping("/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("reviewId") Integer reviewId) {
        service.delete(SecurityUtils.getCurrentUserId(), reviewId);
    }
}
