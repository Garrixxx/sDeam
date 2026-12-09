package com.example.sdeam.mapper;

import com.example.sdeam.dto.*;
import com.example.sdeam.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.example.sdeam.entity.Tag;
import com.example.sdeam.entity.GameScreenshot;
import com.example.sdeam.entity.Feature;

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

    //商店主页
    List<FeaturedItemDTO> getFeaturedProducts();

    List<ProductSearchItemDTO> getSpecialOffers();

    List<NewReleaseItemDTO> getNewReleases();


    //下面是游戏详情页相关的方法，分这么多是为了避免多对多带来的麻烦
    // 查询商品公共信息、价格及评价统计
    ProductDetailDTO getBasicDetail(
            @Param("productId") Integer productId);

    // 查询游戏特有信息
    GameDetailDTO getGameDetail(
            @Param("productId") Integer productId);

    // 查询游戏标签
    List<Tag> getGameTags(
            @Param("productId") Integer productId);

    // 查询游戏截图
    List<GameScreenshot> getGameScreenshots(
            @Param("productId") Integer productId);

    // 查询游戏支持的语言
    List<LanguageSupportDTO> getGameLanguages(
            @Param("productId") Integer productId);

    // 查询游戏支持的功能
    List<Feature> getGameFeatures(
            @Param("productId") Integer productId);

    // 查询游戏拥有的DLC
    List<ProductSearchItemDTO> getGameDlcs(
            @Param("productId") Integer productId);

    // 查询DLC所属的本体游戏
    ProductSearchItemDTO getBaseGame(
            @Param("productId") Integer productId);

    // 查询捆绑包中的组成商品
    List<ProductSearchItemDTO> getBundleComponents(
            @Param("productId") Integer productId);

    // 查询包含当前商品的捆绑包
    List<ProductSearchItemDTO> getRelatedBundles(
            @Param("productId") Integer productId);
}
