package com.example.sdeam.dto;

import java.util.List;
import java.util.ArrayList;

public class BundleDetailDTO {

    // 捆绑包包含的商品
    private List<ProductSearchItemDTO> components = new ArrayList<>();

    public BundleDetailDTO() {
    }

    public List<ProductSearchItemDTO> getComponents() {
        return components;
    }

    public void setComponents(List<ProductSearchItemDTO> components) {
        this.components = components;
    }
}