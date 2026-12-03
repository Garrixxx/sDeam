package com.example.sdeam.entity;

/**
 * 游戏展示功能。
 */
public class Feature {

    /** 功能主键。 */
    private Integer featureId;

    /** 功能名称，唯一。 */
    private String name;

    /** 功能图标访问路径。 */
    private String iconUrl;

    public Feature() {
    }

    public Integer getFeatureId() {
        return featureId;
    }

    public void setFeatureId(Integer featureId) {
        this.featureId = featureId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIconUrl() {
        return iconUrl;
    }

    public void setIconUrl(String iconUrl) {
        this.iconUrl = iconUrl;
    }
}
