package com.example.sdeam.dto;

import com.example.sdeam.entity.Tag;

import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

// 首页最新发行商品
public class NewReleaseItemDTO extends ProductSearchItemDTO {

    private LocalDate releaseDate;
    private List<Tag> tags = new ArrayList<>();

    public NewReleaseItemDTO() {
    }

    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    public void setReleaseDate(LocalDate releaseDate) {
        this.releaseDate = releaseDate;
    }

    public List<Tag> getTags() {
        return tags;
    }

    public void setTags(List<Tag> tags) {
        this.tags = tags;
    }
}