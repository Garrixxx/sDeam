package com.example.sdeam.entity;

/**
 * 游戏截图。
 */
public class GameScreenshot {

    /** 截图主键。 */
    private Integer screenshotId;

    /** 关联 Game.productId。 */
    private Integer gameProductId;

    /** 截图访问路径。 */
    private String imageUrl;

    /** 展示顺序。 */
    private Integer sortOrder;

    public GameScreenshot() {
    }

    public Integer getScreenshotId() {
        return screenshotId;
    }

    public void setScreenshotId(Integer screenshotId) {
        this.screenshotId = screenshotId;
    }

    public Integer getGameProductId() {
        return gameProductId;
    }

    public void setGameProductId(Integer gameProductId) {
        this.gameProductId = gameProductId;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
