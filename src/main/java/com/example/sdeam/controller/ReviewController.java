package com.example.sdeam.controller;

import com.example.sdeam.dto.ReviewPageDTO;
import com.example.sdeam.service.ReviewService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/review")
public class ReviewController {
    private final ReviewService service;
    public ReviewController(ReviewService service) { this.service = service; }

    @GetMapping("/list")
    public ReviewPageDTO list(@RequestParam("productId") Integer productId,
            @RequestParam(value="recommended", required=false) Boolean recommended,
            @RequestParam(value="sort", required=false) String sort,
            @RequestParam(value="page", required=false) Integer page,
            @RequestParam(value="pageSize", required=false) Integer pageSize) {
        return service.list(productId, recommended, sort, page, pageSize);
    }
}
