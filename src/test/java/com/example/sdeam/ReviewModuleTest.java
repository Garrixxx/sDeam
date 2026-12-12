package com.example.sdeam;

import com.example.sdeam.controller.*;
import com.example.sdeam.dto.*;
import com.example.sdeam.mapper.ReviewMapper;
import com.example.sdeam.mapper.ProductMapper;
import com.example.sdeam.service.ReviewService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

/** 只允许独立库；真实 MySQL、事务代理及生产 Mapper，不伪造认证。 */
@SpringBootTest
class ReviewModuleTest {
    @Autowired ReviewService service;
    @Autowired ReviewMapper mapper;
    @Autowired ProductMapper products;
    @Autowired JdbcTemplate jdbc;
    @Autowired ReviewController controller;
    MockMvc mvc;
    final int product = 91001;

    @BeforeEach void prepare() {
        assertTrue(jdbc.queryForObject("SELECT DATABASE()", String.class).startsWith("sdeam_review_test_"),
                "Run via scripts/review/verify.py against an isolated database");
        jdbc.update("INSERT INTO product VALUES (?, '评论测试', '', '', '/test.jpg', 'GAME', 'ON_SALE', 0)", product);
        jdbc.update("INSERT INTO game VALUES (?,100,'2024-01-01','','','','')", product);
        for (int id=91001; id<=91003; id++)
            jdbc.update("INSERT INTO `user` (user_id, username, nickname, email, password_hash, created_at) VALUES (?, ?, '同名作者', ?, '', NOW())",id,"review-"+id,id+"@review.invalid");
        own(91001);
        mvc=MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new ReviewExceptionHandler()).build();
    }
    void own(int user) {
        // 仅测试夹具，来源引用临时库已有 OrderItem；生产代码没有 Library 写入。
        jdbc.update("INSERT INTO library(user_id, product_id, order_item_id, acquired_at) VALUES (?, ?, 1, NOW())",user,product);
    }
    @AfterEach void cleanup() {
        if (!jdbc.queryForObject("SELECT DATABASE()",String.class).startsWith("sdeam_review_test_")) return;
        jdbc.update("DELETE FROM review WHERE product_id=?",product);
        jdbc.update("DELETE FROM library WHERE product_id=?",product);
        jdbc.update("DELETE FROM game WHERE product_id=?",product);
        jdbc.update("DELETE FROM product WHERE product_id=?",product);
        jdbc.update("DELETE FROM `user` WHERE user_id BETWEEN 91001 AND 91003");
    }
    ReviewRequest request(Boolean rec, String text) {
        ReviewRequest r=new ReviewRequest();r.setProductId(product);r.setRecommended(rec);r.setContent(text);return r;
    }
    void status(int code, org.junit.jupiter.api.function.Executable action) {
        assertEquals(code,assertThrows(ResponseStatusException.class,action).getStatusCode().value());
    }
    List<Integer> ids(ReviewPageDTO page) { return page.getItems().stream().map(ReviewDTO::getReviewId).toList(); }

    @Test void anonymousListAndPrivateFields() throws Exception {
        service.create(91001,request(true,"好玩"));
        var response=mvc.perform(get("/api/review/list").param("productId","91001")).andReturn().getResponse();
        assertEquals(200,response.getStatus());
        var json=JsonMapper.builder().build().readTree(response.getContentAsString());
        assertEquals(5,json.size()); assertEquals(1,json.path("total").asInt());
        var item=json.path("items").get(0);
        assertEquals(9,item.size()); assertEquals("同名作者",item.path("nickname").asString()); assertEquals("review-91001",item.path("username").asString());
        assertFalse(item.has("email"));assertFalse(item.has("passwordHash"));
    }
    @Test void filterSortAndPagination() {
        var a=service.create(91001,request(true,"a"));own(91002);own(91003);
        var b=service.create(91002,request(false,"b"));var c=service.create(91003,request(true,"c"));
        assertEquals(a.getNickname(), b.getNickname());
        assertNotEquals(a.getUserId(), b.getUserId());
        assertNotEquals(a.getUsername(), b.getUsername());
        jdbc.update("UPDATE review SET created_at='2026-01-01', updated_at=NOW() WHERE product_id=?",product);
        assertEquals(List.of(c.getReviewId(),b.getReviewId(),a.getReviewId()),ids(service.list(product,null,null,1,20)));
        assertEquals(List.of(a.getReviewId(),b.getReviewId(),c.getReviewId()),ids(service.list(product,null,"oldest",1,20)));
        assertEquals(List.of(c.getReviewId(),a.getReviewId()),ids(service.list(product,true,null,1,20)));
        assertEquals(List.of(b.getReviewId()),ids(service.list(product,false,null,1,20)));
        var page=service.list(product,null,null,2,2);
        assertEquals(3,page.getTotal());assertEquals(2,page.getTotalPages());assertEquals(List.of(a.getReviewId()),ids(page));
        assertTrue(service.list(product,null,null,Integer.MAX_VALUE,100).getItems().isEmpty());
        var normalized=service.list(product,null,null,0,0);assertEquals(1,normalized.getPage());assertEquals(20,normalized.getPageSize());
        assertEquals(100,service.list(product,null,null,1,999).getPageSize());
        status(400,()->service.list(product,null,"newest; DROP TABLE review",1,20));
        jdbc.update("UPDATE review SET created_at='2025-01-01' WHERE review_id=?",c.getReviewId());
        assertEquals(List.of(b.getReviewId(),a.getReviewId(),c.getReviewId()),ids(service.list(product,null,null,1,20)));
    }
    @Test void emptyMissingAndHttpBinding() throws Exception {
        assertEquals(0,service.list(product,null,null,null,null).getTotalPages());
        assertTrue(service.list(product,null,null,null,null).getItems().isEmpty());
        status(404,()->service.list(1999999999,null,null,1,20));
        status(400,()->service.list(0,null,null,1,20));
        for(String key:List.of("productId","recommended","page","pageSize")) {
            var req=get("/api/review/list");
            if (!key.equals("productId")) req.param("productId","91001");
            req.param(key,"abc"); assertEquals(400,mvc.perform(req).andReturn().getResponse().getStatus());
        }
        var response=mvc.perform(get("/api/review/list").param("productId","1999999999")).andReturn().getResponse();
        assertEquals(404,response.getStatus());assertTrue(response.getContentAsString().contains("message"));
        assertEquals(400,mvc.perform(get("/api/review/list")).andReturn().getResponse().getStatus());
    }
    @Test void createTrimMineAndDuplicate() {
        assertNull(service.mine(91001,product).getReview());assertTrue(service.mine(91001,product).getCanCreate());
        assertFalse(service.mine(91002,product).getCanCreate());
        var review=service.create(91001,request(true,"  内容  "));
        assertEquals("内容",review.getContent());assertEquals(91001,review.getUserId());
        assertEquals(review.getCreatedAt(),review.getUpdatedAt());
        var mine=service.mine(91001,product);assertFalse(mine.getCanCreate());assertTrue(mine.getCanUpdate());assertTrue(mine.getCanDelete());
        status(409,()->service.create(91001,request(false,"重复")));
        status(403,()->service.create(91002,request(true,"无资格")));
        var missing=request(true,"missing");missing.setProductId(1999999999);status(404,()->service.create(91001,missing));
    }
    @Test void validationAndLoginRequired() {
        for(String s:Arrays.asList(null,""," ","\n\t","\u3000","a".repeat(2001))) status(400,()->service.create(91001,request(true,s)));
        status(400,()->service.create(91001,request(null,"hello")));
        status(400,()->service.create(91001,null));
        status(401,()->service.create(null,request(true,"hello")));
        status(401,()->service.mine(null,product));status(401,()->service.update(null,1,request(true,"x")));status(401,()->service.delete(null,1));
        assertEquals(2000,service.create(91001,request(false,"好".repeat(2000))).getContent().length());
    }
    @Test void unicodeLength() {
        String emoji=new String(Character.toChars(0x1F600));
        assertEquals(emoji.repeat(2000),service.create(91001,request(true,emoji.repeat(2000))).getContent());
    }
    @Test void updateAndDeleteAuthorizationAndStatistics() {
        var a=service.create(91001,request(true,"a")); own(91002); service.create(91002,request(true,"b"));
        assertEquals(2,products.getBasicDetail(product).getReviewCount());
        assertEquals(100,products.getBasicDetail(product).getPositiveRate().intValue());
        status(403,()->service.update(91002,a.getReviewId(),request(false,"偷改")));
        status(403,()->service.delete(91002,a.getReviewId()));
        var forged=request(false,"  修改  ");forged.setProductId(2);
        var changed=service.update(91001,a.getReviewId(),forged);
        assertEquals(product,changed.getProductId());assertEquals(a.getCreatedAt(),changed.getCreatedAt());
        assertEquals("修改",changed.getContent());assertFalse(changed.getUpdatedAt().isBefore(changed.getCreatedAt()));
        assertEquals(50,products.getBasicDetail(product).getPositiveRate().intValue());
        service.delete(91001,a.getReviewId());assertEquals(1,products.getBasicDetail(product).getReviewCount());
        status(404,()->service.delete(91001,a.getReviewId()));
        service.create(91001,request(true,"重新评价"));assertEquals(2,mapper.count(product,null));
    }
    @Test void refundKeepsReviewButDisallowsUpdateAndAllowsDelete() {
        var a=service.create(91001,request(true,"a"));
        jdbc.update("DELETE FROM library WHERE user_id=91001 AND product_id=?",product);
        assertEquals(1,mapper.count(product,null));
        var state=service.mine(91001,product);assertFalse(state.getOwnsProduct());assertFalse(state.getCanCreate());assertFalse(state.getCanUpdate());assertTrue(state.getCanDelete());
        status(403,()->service.update(91001,a.getReviewId(),request(false,"退款后")));
        service.delete(91001,a.getReviewId());status(403,()->service.create(91001,request(true,"退款后")));
        assertEquals(0,products.getBasicDetail(product).getReviewCount());assertNull(products.getBasicDetail(product).getPositiveRate());
    }
    @Test void missingReviewAndInvalidUpdate() {
        status(404,()->service.update(91001,1999999999,request(true,"x")));
        status(404,()->service.delete(91001,1999999999));
        status(400,()->service.delete(91001,0));
        var a=service.create(91001,request(true,"原文"));
        status(400,()->service.update(91001,a.getReviewId(),request(null,"x")));
        status(400,()->service.update(91001,a.getReviewId(),request(false," ")));
        assertEquals("原文",mapper.findById(a.getReviewId()).getContent());
    }
    @Test void dlcUsesDirectOwnershipAndBundleRejectsReviews() {
        for (String type:List.of("DLC","BUNDLE")) {
            jdbc.update("UPDATE product SET product_type=? WHERE product_id=?",type,product);
            if (type.equals("BUNDLE")) {
                status(404,()->service.list(product,null,null,1,20));
                status(404,()->service.create(91001,request(true,type)));
                continue;
            }
            assertTrue(service.mine(91001,product).getOwnsProduct());
            assertFalse(service.mine(91002,product).getCanCreate());
            status(403,()->service.create(91002,request(true,"未拥有")));
            var a=service.create(91001,request(true,type));
            service.delete(91001,a.getReviewId());
        }
    }
    @Test void concurrentCreateUsesUniqueConstraint() throws Exception {
        ExecutorService pool=Executors.newFixedThreadPool(2);CountDownLatch ready=new CountDownLatch(2);CountDownLatch start=new CountDownLatch(1);
        Callable<Integer> call=()->{ready.countDown();assertTrue(start.await(10,TimeUnit.SECONDS));
            try {service.create(91001,request(true,"并发"));return 201;}
            catch(ResponseStatusException ex){return ex.getStatusCode().value();}};
        try {
            var a=pool.submit(call);var b=pool.submit(call);assertTrue(ready.await(10,TimeUnit.SECONDS));start.countDown();
            var result=new ArrayList<>(List.of(a.get(15,TimeUnit.SECONDS),b.get(15,TimeUnit.SECONDS)));Collections.sort(result);
            assertEquals(List.of(201,409),result);assertEquals(1,mapper.count(product,null));
        } finally {start.countDown();pool.shutdownNow();}
    }
}
