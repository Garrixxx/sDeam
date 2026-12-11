package com.example.sdeam.dto;

import java.time.LocalDateTime;
import java.util.List;

public class ReviewPageDTO {
    private List<ReviewDTO> items;
    private long total;
    private int page;
    private int pageSize;
    private long totalPages;
    public List<ReviewDTO> getItems() { return items; }
    public void setItems(List<ReviewDTO> items) { this.items = items; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }
    public int getPageSize() { return pageSize; }
    public void setPageSize(int pageSize) { this.pageSize = pageSize; }
    public long getTotalPages() { return totalPages; }
    public void setTotalPages(long totalPages) { this.totalPages = totalPages; }
}
