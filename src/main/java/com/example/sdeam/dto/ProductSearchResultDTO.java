package com.example.sdeam.dto;

import java.util.List;

// 一整页的搜索结果
public class ProductSearchResultDTO {

    private List<ProductSearchItemDTO> items;
    private Long total;
    private Integer page;
    private Integer pageSize;
    private Long totalPages;

    // 无参构造函数
    public ProductSearchResultDTO() {
    }

    // 全参构造函数
    public ProductSearchResultDTO(
            List<ProductSearchItemDTO> items,
            Long total,
            Integer page,
            Integer pageSize,
            Long totalPages) {
        this.items = items;
        this.total = total;
        this.page = page;
        this.pageSize = pageSize;
        this.totalPages = totalPages;
    }

    public List<ProductSearchItemDTO> getItems() {
        return items;
    }

    public void setItems(List<ProductSearchItemDTO> items) {
        this.items = items;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }

    public Integer getPage() {
        return page;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public Integer getPageSize() {
        return pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    public Long getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(Long totalPages) {
        this.totalPages = totalPages;
    }
}
