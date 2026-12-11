package com.example.sdeam;

import com.example.sdeam.dto.*;
import com.example.sdeam.mapper.ProductMapper;
import com.example.sdeam.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

/** 用损坏的 Mapper 响应验证异常保护；不写入真实数据库。 */
class ProductDetailValidationTest {
    private ProductSearchItemDTO price(boolean valid) {
        ProductSearchItemDTO item = new ProductSearchItemDTO();
        item.setOriginalPrice(BigDecimal.TEN);
        if (valid) item.setFinalPrice(BigDecimal.TEN);
        return item;
    }

    private ProductService service(String type, String broken) {
        ProductDetailDTO detail = new ProductDetailDTO();
        detail.setProductType(type);
        detail.setOriginalPrice(BigDecimal.TEN);
        detail.setFinalPrice(BigDecimal.TEN);
        ProductMapper mapper = (ProductMapper) Proxy.newProxyInstance(
                ProductMapper.class.getClassLoader(), new Class<?>[]{ProductMapper.class}, (p, method, args) -> {
            switch (method.getName()) {
                case "getBasicDetail": return detail;
                case "getGameDetail": return new GameDetailDTO();
                case "getBaseGame": return price(!"base".equals(broken));
                case "getBundleComponents": return "empty".equals(broken) ? List.of() : List.of(price(!"component".equals(broken)));
                case "getRelatedBundles": return List.of(price(!"related".equals(broken)));
                case "getGameDlcs": return List.of(price(!"dlc".equals(broken)));
                default: return List.of();
            }
        });
        ProductService service = new ProductService();
        ReflectionTestUtils.setField(service, "productMapper", mapper);
        return service;
    }

    @Test void rejectsIncompleteRelatedPrices() {
        for (String[] scenario : new String[][]{{"DLC","base"},{"BUNDLE","component"},{"BUNDLE","empty"},{"GAME","related"},{"GAME","dlc"}}) {
            ResponseStatusException error = assertThrows(ResponseStatusException.class,
                    () -> service(scenario[0], scenario[1]).getProductDetail(1000));
            assertEquals(500, error.getStatusCode().value());
        }
    }

    @Test void acceptsCompletePricesForAllTypes() {
        for (String type : List.of("GAME", "DLC", "BUNDLE")) {
            assertEquals(BigDecimal.TEN, service(type, "").getProductDetail(1000).getFinalPrice());
        }
    }
}
