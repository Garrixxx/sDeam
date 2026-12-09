package com.example.sdeam.dto;

import java.util.List;
import java.util.ArrayList;

// 商店首页的完整数据
public class StoreHomeDTO {

    // 精选与推荐
    private List<FeaturedItemDTO> featured = new ArrayList<>();

    // 特别优惠
    private List<ProductSearchItemDTO> specialOffers = new ArrayList<>();

    // 最新发行
    private List<NewReleaseItemDTO> newReleases = new ArrayList<>();

    public StoreHomeDTO() {
    }

    public StoreHomeDTO(
            List<FeaturedItemDTO> featured,
            List<ProductSearchItemDTO> specialOffers,
            List<NewReleaseItemDTO> newReleases) {

        this.featured = featured;
        this.specialOffers = specialOffers;
        this.newReleases = newReleases;
    }

    public List<FeaturedItemDTO> getFeatured() {
        return featured;
    }

    public void setFeatured(List<FeaturedItemDTO> featured) {
        this.featured = featured;
    }

    public List<ProductSearchItemDTO> getSpecialOffers() {
        return specialOffers;
    }

    public void setSpecialOffers(List<ProductSearchItemDTO> specialOffers) {
        this.specialOffers = specialOffers;
    }

    public List<NewReleaseItemDTO> getNewReleases() {
        return newReleases;
    }

    public void setNewReleases(List<NewReleaseItemDTO> newReleases) {
        this.newReleases = newReleases;
    }
}