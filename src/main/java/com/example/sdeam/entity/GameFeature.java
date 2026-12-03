package com.example.sdeam.entity;

/**
 * 游戏与展示功能的关联。
 */
public class GameFeature {

    /** 关联 Game.productId，与 featureId 组成联合主键。 */
    private Integer gameProductId;

    /** 关联 Feature，与 gameProductId 组成联合主键。 */
    private Integer featureId;

    public GameFeature() {
    }

    public Integer getGameProductId() {
        return gameProductId;
    }

    public void setGameProductId(Integer gameProductId) {
        this.gameProductId = gameProductId;
    }

    public Integer getFeatureId() {
        return featureId;
    }

    public void setFeatureId(Integer featureId) {
        this.featureId = featureId;
    }
}
