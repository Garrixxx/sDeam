package com.example.sdeam.service;

import com.example.sdeam.dto.*;
import com.example.sdeam.entity.Tag;
import com.example.sdeam.mapper.ProductMapper;
import com.example.sdeam.mapper.TagMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.example.sdeam.dto.ProductDetailDTO;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

//告诉spring这是一个业务层组件，改对象就会被注册
@Service  //但其实功能上和@component没有区别只是多了业务层这个语义
public class ProductService {
    @Autowired
    private TagMapper tagMapper;
    @Autowired
    private ProductMapper productMapper;

    public List<Tag> getAllTags()
    {
        return tagMapper.findAll();
    }

    public ProductSearchResultDTO searchItem(String keyword, BigDecimal maxPrice,
                                             BigDecimal minPrice, List<Integer> tagIds,
                                             String sort, Integer page,Integer pageSize)
    {
        //bigdecimal不能用比较符
        //由于允许不传入价格参数，如果不写！=null，在调用compareTo的时候可能会出现空指针异常
        //所以这里用的是短路and
        if (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) < 0)
        {
            //bigdecimal是不可变对象，重新赋值就是重新创建一个对象
            minPrice = BigDecimal.ZERO;
        }
        if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) < 0)
        {
            //bigdecimal是不可变对象，重新赋值就是重新创建一个对象
            maxPrice = BigDecimal.ZERO;
        }
        if(maxPrice != null && minPrice != null && maxPrice.compareTo(minPrice) < 0)
        {
            BigDecimal temp = minPrice;
            minPrice = maxPrice;
            maxPrice = temp;
        }

        if(keyword != null)
        {
            keyword = keyword.trim();//去除首尾空格
        }

        //分页参数的边界处理
        if(page == null || page < 1)
        {
            page = 1;
        }
        if(pageSize == null || pageSize < 1)
        {
            pageSize = 20;
        }
        if(pageSize > 100)
        {
            pageSize = 100;
        }

        long offset = (long) (page - 1)*pageSize;
        //total是有多少条符合条件的，totalpages是要多少页
        long total = productMapper.countProducts(keyword,maxPrice,minPrice,tagIds);
        long totalPages = total / pageSize + (total % pageSize == 0 ? 0 : 1); // 向上取整，避免加法溢出
        List<ProductSearchItemDTO> items = productMapper.searchProducts(keyword,maxPrice,minPrice,tagIds,sort,pageSize,offset);
        return new ProductSearchResultDTO(items,total,page,pageSize,totalPages);
    }

    //商店主页
    public StoreHomeDTO getStoreHome()
    {
        StoreHomeDTO home = new StoreHomeDTO();
        home.setFeatured(productMapper.getFeaturedProducts());
        home.setNewReleases(productMapper.getNewReleases());
        home.setSpecialOffers(productMapper.getSpecialOffers());

        return home;
    }

    //商品详情
    public ProductDetailDTO getProductDetail(Integer productId) {

        // 1. 校验商品ID
        if (productId == null || productId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "商品ID不合法");
        }

        // 2. 查询商品公共信息
        ProductDetailDTO detail =
                productMapper.getBasicDetail(productId);

        // 商品不存在
        if (detail == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "商品不存在");
        }

        // 商品价格数据异常
        if (detail.getOriginalPrice() == null || detail.getFinalPrice() == null) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR, "商品价格数据异常");
        }

        // 3. 根据商品类型查询特有信息
        switch (detail.getProductType()) {

            case "GAME":

                GameDetailDTO game =
                        productMapper.getGameDetail(productId);

                if (game == null) {
                    throw new ResponseStatusException(
                            HttpStatus.INTERNAL_SERVER_ERROR, "游戏数据异常");
                }

                game.setTags(productMapper.getGameTags(productId));

                game.setScreenshots(
                        productMapper.getGameScreenshots(productId));

                game.setLanguages(
                        productMapper.getGameLanguages(productId));

                game.setFeatures(
                        productMapper.getGameFeatures(productId));

                game.setDlcs(
                        productMapper.getGameDlcs(productId));

                detail.setGame(game);
                break;

            case "DLC":

                DlcDetailDTO dlc = new DlcDetailDTO();

                dlc.setBaseGame(
                        productMapper.getBaseGame(productId));

                if (dlc.getBaseGame() == null) {
                    throw new ResponseStatusException(
                            HttpStatus.INTERNAL_SERVER_ERROR, "DLC本体数据异常");
                }

                detail.setDlc(dlc);
                break;

            case "BUNDLE":

                BundleDetailDTO bundle = new BundleDetailDTO();

                bundle.setComponents(
                        productMapper.getBundleComponents(productId));

                detail.setBundle(bundle);
                break;

            default:

                throw new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR, "未知商品类型");
        }

        // 4. 查询关联捆绑包
        // 只有游戏和DLC才可能被捆绑包包含
        if (!"BUNDLE".equals(detail.getProductType())) {
            detail.setRelatedBundles(
                    productMapper.getRelatedBundles(productId));
        }

        // 关联摘要也必须有完整价格，避免损坏数据被当成正常商品展示。
        if (detail.getDlc() != null) {
            checkRelatedPrice(detail.getDlc().getBaseGame());
        }
        if (detail.getBundle() != null) {
            if (detail.getBundle().getComponents().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "捆绑包组成数据异常");
            }
            for (ProductSearchItemDTO item : detail.getBundle().getComponents()) {
                checkRelatedPrice(item);
            }
        }
        if (detail.getGame() != null) {
            for (ProductSearchItemDTO item : detail.getGame().getDlcs()) {
                checkRelatedPrice(item);
            }
        }
        for (ProductSearchItemDTO item : detail.getRelatedBundles()) {
            checkRelatedPrice(item);
        }

        // 5. 返回完整的商品详情
        return detail;
    }
    private void checkRelatedPrice(ProductSearchItemDTO item) {
        if (item == null || item.getOriginalPrice() == null || item.getFinalPrice() == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "关联商品价格数据异常");
        }
    }
}
