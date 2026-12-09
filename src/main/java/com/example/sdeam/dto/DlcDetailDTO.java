package com.example.sdeam.dto;

public class DlcDetailDTO {

    // DLC 所属的本体游戏
    private ProductSearchItemDTO baseGame;

    public DlcDetailDTO() {
    }

    public ProductSearchItemDTO getBaseGame() {
        return baseGame;
    }

    public void setBaseGame(ProductSearchItemDTO baseGame) {
        this.baseGame = baseGame;
    }
}