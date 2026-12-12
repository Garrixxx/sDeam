package com.example.sdeam;

import com.example.sdeam.controller.ProductController;
import com.example.sdeam.dto.ProductSearchItemDTO;
import com.example.sdeam.dto.ProductSearchResultDTO;
import com.example.sdeam.service.ProductService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.transaction.AfterTransaction;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 使用真实 MySQL 和生产 Mapper；测试修改全部在事务结束后回滚。 */
@SpringBootTest
@Transactional
class ProductSearchTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired ProductService service;
    @Autowired ProductController controller;
    MockMvc mvc;
    // 使用独立负数 ID；先确认没有冲突，不重置原表或修改 AUTO_INCREMENT。
    final int base = -100000;
    List<Map<String, Object>> originalProducts;

    @BeforeEach
    void prepare() {
        originalProducts = jdbc.queryForList("SELECT product_id, status FROM product ORDER BY product_id");
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM product WHERE product_id BETWEEN -99999 AND -99991", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM `user` WHERE user_id BETWEEN -99999 AND -99996", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM tag WHERE tag_id IN (-99999,-99998)", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM review WHERE review_id BETWEEN -99999 AND -99991", Integer.class));
        // 只在当前事务中隐藏原有在售商品，保证空关键词也有确定的完整预期。
        jdbc.update("UPDATE product SET status = 'OFF_SALE' WHERE status = 'ON_SALE'");
        String suffix = UUID.randomUUID().toString();
        for (int i = 1; i <= 4; i++) jdbc.update("INSERT INTO `user` (user_id, username, nickname, email, password_hash, created_at) VALUES (?, ?, '搜索测试用户', ?, '', NOW())",
                base+i, "search-"+i+suffix, i+suffix+"@test.invalid");
        jdbc.update("INSERT INTO tag VALUES (-99999, ?),(-99998, ?)", "search-a-"+suffix, "search-b-"+suffix);
        String[] types = {"GAME", "GAME", "GAME", "DLC", "BUNDLE", "GAME", "DLC", "BUNDLE", "GAME"};
        String[] discounts = {"0.2", "0", "0", "0.5", "0.1", "0.5", "0", "0", "0"};
        for (int i = 1; i <= 9; i++) {
            jdbc.update("INSERT INTO product VALUES (?, ?, '', '', '/test.jpg', ?, ?, ?)",
                    base+i, "测试商品" + i, types[i-1], i == 9 ? "OFF_SALE" : "ON_SALE", discounts[i-1]);
        }
        jdbc.update("INSERT INTO game VALUES (-99999,100,'2024-01-01','','','',''),(-99998,80,'2024-01-01','','','',''),"
                + "(-99997,0,NULL,'','','',''),(-99994,0.05,'2023-01-01','','','',''),(-99991,1,'2025-01-01','','','','')");
        jdbc.update("INSERT INTO dlc VALUES (-99996,-99999,40),(-99993,-99999,0)");
        jdbc.update("INSERT INTO bundle VALUES (-99995),(-99992)");
        jdbc.update("INSERT INTO bundle_component VALUES (-99995,-99999),(-99995,-99996),(-99992,-99998),(-99992,-99997)");
        jdbc.update("INSERT INTO game_tag VALUES (-99999,-99999),(-99999,-99998),(-99998,-99999),(-99997,-99998),(-99991,-99999)");
        // 这些评测只用于搜索聚合，不测试评测发布资格。
        int reviewId = base+1;
        int[][] reviews = {{1,1,0},{2,1,1,0,0},{3,0},{4,1},{8,1}};
        for (int[] row : reviews) {
            for (int i = 1; i < row.length; i++) {
                jdbc.update("INSERT INTO review VALUES (?, ?, ?, ?, '', NOW(), NOW())",
                        reviewId++, base+i, base+row[0], row[i]);
            }
        }
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @AfterTransaction
    void verifyRollback() {
        assertEquals(originalProducts, jdbc.queryForList("SELECT product_id, status FROM product ORDER BY product_id"));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM `user` WHERE user_id BETWEEN -99999 AND -99996", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM tag WHERE tag_id IN (-99999,-99998)", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM review WHERE review_id BETWEEN -99999 AND -99991", Integer.class));
    }

    ProductSearchResultDTO search(String keyword, String min, String max, List<Integer> tags,
                                  String sort, Integer page, Integer size) {
        return service.searchItem(keyword, max == null ? null : new BigDecimal(max),
                min == null ? null : new BigDecimal(min), tags == null ? null : tags.stream().map(id -> base+id).toList(), sort, page, size);
    }

    List<Integer> ids(ProductSearchResultDTO result) {
        return result.getItems().stream().map(item -> item.getProductId()-base).toList();
    }

    @Test void keywordsAndThreeProductTypes() {
        for (String keyword : new String[]{null, "", "   ", "测试商品"}) {
            var result = search(keyword,null,null,null,null,null,null);
            assertEquals(List.of(1,2,3,4,5,6,7,8), ids(result));
            assertEquals(8L, result.getTotal());
        }
        for (int id : new int[]{1,4,5}) {
            assertEquals(List.of(id), ids(search("  测试商品"+id+"  ",null,null,null,null,1,20)));
        }
        var empty = search("不存在",null,null,null,null,1,20);
        assertTrue(empty.getItems().isEmpty());
        assertEquals(0L, empty.getTotal());
        assertEquals(0L, empty.getTotalPages());
    }

    @Test void pricesAndBundleDiscountAndRounding() {
        var items = search(null,null,null,null,null,1,20).getItems();
        assertEquals(0, new BigDecimal("140").compareTo(items.get(4).getOriginalPrice()));
        assertEquals(0, new BigDecimal("126").compareTo(items.get(4).getFinalPrice()));
        assertEquals(0, new BigDecimal("0.03").compareTo(items.get(5).getFinalPrice()));
        assertEquals(List.of(1,2,8), ids(search(null,"80","80",null,null,1,20)));
        assertEquals(List.of(3,7), ids(search(null,null,"0",null,null,1,20)));
        assertEquals(List.of(3,7), ids(search(null,"-10","-1",null,null,1,20)));
        assertEquals(List.of(1,2,4,8), ids(search(null,"80","20",null,null,1,20)));
        assertEquals(List.of(3,4,6,7), ids(search(null,"20","-5",null,null,1,20)));
        assertEquals(List.of(1,2,5,8), ids(search(null,"80",null,null,null,1,20)));
        assertEquals(List.of(6), ids(search(null,"0.025","0.035",null,null,1,20)));
    }

    @Test void tagsAreAndWithoutInheritance() {
        assertEquals(List.of(1,2), ids(search(null,null,null,List.of(1),null,1,20)));
        assertEquals(List.of(1), ids(search(null,null,null,List.of(1,2),null,1,20)));
        assertEquals(List.of(1), ids(search(null,null,null,List.of(1,2,1),null,1,20)));
        assertEquals(0L, search(null,null,null,List.of(999),null,1,20).getTotal());
    }

    @Test void allSortsAreStableAndNullsLast() {
        Map<String,List<Integer>> expected = new LinkedHashMap<>();
        expected.put("price_asc",List.of(3,7,6,4,1,2,8,5));
        expected.put("price_desc",List.of(5,1,2,8,4,6,3,7));
        expected.put("release_desc",List.of(1,2,6,3,4,5,7,8));
        expected.put("rating_desc",List.of(4,1,2,3,5,6,7,8));
        for (var entry : expected.entrySet()) {
            assertEquals(entry.getValue(), ids(search(null,null,null,null,entry.getKey(),1,20)),entry.getKey());
        }
        for (String sort : new String[]{null,"","bad","PRICE_ASC","price_asc; DROP TABLE product"}) {
            assertEquals(List.of(1,2,3,4,5,6,7,8),ids(search(null,null,null,null,sort,1,20)));
        }
    }

    @Test void paginationAndLargeOffsets() {
        for (int page = 1; page <= 5; page++) {
            var result = search(null,null,null,null,null,page,3);
            assertEquals(8L,result.getTotal());
            assertEquals(3L,result.getTotalPages());
            assertEquals(page,result.getPage());
            assertEquals(List.of(1,2,3,4,5,6,7,8).stream().skip((page-1)*3L).limit(3).toList(),ids(result));
        }
        var huge = search(null,null,null,null,null,Integer.MAX_VALUE,100);
        assertTrue(huge.getItems().isEmpty());
        assertEquals(8L,huge.getTotal());
        for (Integer invalid : Arrays.asList(null,0,-1,Integer.MIN_VALUE)) {
            var result = search(null,null,null,null,null,invalid,invalid);
            assertEquals(1,result.getPage());
            assertEquals(20,result.getPageSize());
        }
        assertEquals(100,search(null,null,null,null,null,1,Integer.MAX_VALUE).getPageSize());
    }

    @Test void combinedFiltersCountAndPagination() {
        // 独立的固定预期：售价 0～80、标签1，只有1和2，且两者主排序值相同。
        for (String sort : new String[]{null,"price_asc","price_desc","release_desc","rating_desc"}) {
            for (int page = 1; page <= 3; page++) {
                var result = search(" 测试商品 ","0","80",List.of(1,1),sort,page,1);
                assertEquals(2L,result.getTotal());
                assertEquals(2L,result.getTotalPages());
                assertEquals(page <= 2 ? List.of(page) : List.of(),ids(result));
            }
        }
    }

    @Test void httpBindingAndFullJsonShape() throws Exception {
        var response = mvc.perform(get("/api/store/search").param("keyword","测试商品")
                .param("tagIds","-99999,-99998,-99999").param("sort","rating_desc").param("page","1").param("pageSize","1"))
                .andReturn().getResponse();
        assertEquals(200,response.getStatus());
        var json = JsonMapper.builder().build().readTree(response.getContentAsString());
        assertEquals(5,json.size());
        assertEquals(1,json.path("total").asInt());
        assertEquals(1,json.path("totalPages").asInt());
        assertEquals(1,json.path("page").asInt());
        assertEquals(1,json.path("pageSize").asInt());
        var item = json.path("items").get(0);
        assertEquals(6,item.size());
        assertEquals(base+1,item.path("productId").asInt());
        assertTrue(item.path("name").isString());
        assertEquals("/test.jpg",item.path("coverUrl").asString());
        assertEquals(100,item.path("originalPrice").asInt());
        assertEquals(80,item.path("finalPrice").asInt());
        assertEquals(0.2,item.path("discountRate").asDouble());
        var repeated = mvc.perform(get("/api/store/search").param("tagIds","-99999","-99998"))
                .andReturn().getResponse();
        assertEquals(200,repeated.getStatus());
        assertEquals(1,JsonMapper.builder().build().readTree(repeated.getContentAsString()).path("total").asInt());
        assertEquals(200,mvc.perform(get("/api/store/search").param("page","").param("sort",""))
                .andReturn().getResponse().getStatus());
        assertEquals(200,mvc.perform(get("/api/store/search").param("minPrice","").param("maxPrice",""))
                .andReturn().getResponse().getStatus());
    }

    @Test void httpInvalidNumericParameters() throws Exception {
        for (String key : new String[]{"page","pageSize","minPrice","maxPrice","tagIds"}) {
            assertEquals(400,mvc.perform(get("/api/store/search").param(key,"abc"))
                    .andReturn().getResponse().getStatus(),key);
        }
        for (String key : new String[]{"page","pageSize"}) {
            assertEquals(400,mvc.perform(get("/api/store/search").param(key,"2147483648"))
                    .andReturn().getResponse().getStatus());
        }
    }
}
