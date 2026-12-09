package com.example.sdeam.dto;

import com.example.sdeam.entity.Tag;
import com.example.sdeam.entity.GameScreenshot;
import com.example.sdeam.entity.Feature;

import java.time.LocalDate;
import java.util.List;
import java.util.ArrayList;

public class GameDetailDTO {

    // 游戏基本信息
    private LocalDate releaseDate;
    private String developer;
    private String publisher;

    // 系统配置要求
    private String minimumRequirements;
    private String recommendedRequirements;

    // 游戏关联信息
    private List<Tag> tags = new ArrayList<>();
    private List<GameScreenshot> screenshots = new ArrayList<>();
    private List<LanguageSupportDTO> languages = new ArrayList<>();
    private List<Feature> features = new ArrayList<>();

    // 该游戏的 DLC
    private List<ProductSearchItemDTO> dlcs = new ArrayList<>();

    public GameDetailDTO() {
    }

    public LocalDate getReleaseDate() {
        return releaseDate;
    }

    public void setReleaseDate(LocalDate releaseDate) {
        this.releaseDate = releaseDate;
    }

    public String getDeveloper() {
        return developer;
    }

    public void setDeveloper(String developer) {
        this.developer = developer;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public String getMinimumRequirements() {
        return minimumRequirements;
    }

    public void setMinimumRequirements(String minimumRequirements) {
        this.minimumRequirements = minimumRequirements;
    }

    public String getRecommendedRequirements() {
        return recommendedRequirements;
    }

    public void setRecommendedRequirements(String recommendedRequirements) {
        this.recommendedRequirements = recommendedRequirements;
    }

    public List<Tag> getTags() {
        return tags;
    }

    public void setTags(List<Tag> tags) {
        this.tags = tags;
    }

    public List<GameScreenshot> getScreenshots() {
        return screenshots;
    }

    public void setScreenshots(List<GameScreenshot> screenshots) {
        this.screenshots = screenshots;
    }

    public List<LanguageSupportDTO> getLanguages() {
        return languages;
    }

    public void setLanguages(List<LanguageSupportDTO> languages) {
        this.languages = languages;
    }

    public List<Feature> getFeatures() {
        return features;
    }

    public void setFeatures(List<Feature> features) {
        this.features = features;
    }

    public List<ProductSearchItemDTO> getDlcs() {
        return dlcs;
    }

    public void setDlcs(List<ProductSearchItemDTO> dlcs) {
        this.dlcs = dlcs;
    }
}