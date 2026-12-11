package com.example.sdeam.dto;
import java.util.List;
public record PageDTO<T>(List<T> items, long total, int page, int pageSize, long totalPages) {
    public static int size(int size) { return size < 1 ? 20 : Math.min(size, 100); }
    public static long offset(int page, int size) { return (Math.max(page,1)-1L)*size; }
    public static <T> PageDTO<T> of(List<T> items, long total, int page, int size) {
        return new PageDTO<>(items,total,Math.max(page,1),size,total/size+(total%size==0?0:1));
    }
}
