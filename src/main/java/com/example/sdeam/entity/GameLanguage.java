package com.example.sdeam.entity;

/**
 * 游戏的语言支持。
 */
public class GameLanguage {

    /** 关联 Game.productId，与 languageId 组成联合主键。 */
    private Integer gameProductId;

    /** 关联 Language，与 gameProductId 组成联合主键。 */
    private Integer languageId;

    /** 是否支持界面语言。 */
    private Boolean interfaceSupported;

    /** 是否支持配音。 */
    private Boolean audioSupported;

    /** 是否支持字幕。 */
    private Boolean subtitleSupported;

    public GameLanguage() {
    }

    public Integer getGameProductId() {
        return gameProductId;
    }

    public void setGameProductId(Integer gameProductId) {
        this.gameProductId = gameProductId;
    }

    public Integer getLanguageId() {
        return languageId;
    }

    public void setLanguageId(Integer languageId) {
        this.languageId = languageId;
    }

    public Boolean getInterfaceSupported() {
        return interfaceSupported;
    }

    public void setInterfaceSupported(Boolean interfaceSupported) {
        this.interfaceSupported = interfaceSupported;
    }

    public Boolean getAudioSupported() {
        return audioSupported;
    }

    public void setAudioSupported(Boolean audioSupported) {
        this.audioSupported = audioSupported;
    }

    public Boolean getSubtitleSupported() {
        return subtitleSupported;
    }

    public void setSubtitleSupported(Boolean subtitleSupported) {
        this.subtitleSupported = subtitleSupported;
    }
}
