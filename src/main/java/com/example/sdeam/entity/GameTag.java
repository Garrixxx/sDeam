package com.example.sdeam.entity;

/**
 * 游戏与标签的关联。
 */
public class GameTag {

    /** 关联 Game.productId，与 tagId 组成联合主键。 */
    private Integer gameProductId;

    /** 关联 Tag，与 gameProductId 组成联合主键。 */
    private Integer tagId;

    public GameTag() {
    }

    public Integer getGameProductId() {
        return gameProductId;
    }

    public void setGameProductId(Integer gameProductId) {
        this.gameProductId = gameProductId;
    }

    public Integer getTagId() {
        return tagId;
    }

    public void setTagId(Integer tagId) {
        this.tagId = tagId;
    }
}
