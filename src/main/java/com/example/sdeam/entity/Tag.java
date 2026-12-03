package com.example.sdeam.entity;

/**
 * 游戏标签。
 */
public class Tag {

    /** 标签主键。 */
    private Integer tagId;

    /** 标签名称，唯一。 */
    private String name;

    public Tag() {
    }

    public Integer getTagId() {
        return tagId;
    }

    public void setTagId(Integer tagId) {
        this.tagId = tagId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
