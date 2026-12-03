package com.example.sdeam.entity;

/**
 * 语言。
 */
public class Language {

    /** 语言主键。 */
    private Integer languageId;

    /** 语言名称，唯一。 */
    private String name;

    public Language() {
    }

    public Integer getLanguageId() {
        return languageId;
    }

    public void setLanguageId(Integer languageId) {
        this.languageId = languageId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
