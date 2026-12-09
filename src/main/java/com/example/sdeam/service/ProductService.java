package com.example.sdeam.service;

import com.example.sdeam.dto.ProductSearchItemDTO;
import com.example.sdeam.dto.ProductSearchResultDTO;
import com.example.sdeam.entity.Tag;
import com.example.sdeam.mapper.ProductMapper;
import com.example.sdeam.mapper.TagMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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
}
