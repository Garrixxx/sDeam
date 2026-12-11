package com.example.sdeam.dto;

import java.time.LocalDateTime;
import java.util.List;

public class MyReviewDTO {
    private ReviewDTO review;
    private boolean ownsProduct;
    private boolean canCreate;
    private boolean canUpdate;
    private boolean canDelete;
    public ReviewDTO getReview() { return review; }
    public void setReview(ReviewDTO review) { this.review = review; }
    public boolean getOwnsProduct() { return ownsProduct; }
    public void setOwnsProduct(boolean ownsProduct) { this.ownsProduct = ownsProduct; }
    public boolean getCanCreate() { return canCreate; }
    public void setCanCreate(boolean canCreate) { this.canCreate = canCreate; }
    public boolean getCanUpdate() { return canUpdate; }
    public void setCanUpdate(boolean canUpdate) { this.canUpdate = canUpdate; }
    public boolean getCanDelete() { return canDelete; }
    public void setCanDelete(boolean canDelete) { this.canDelete = canDelete; }
}
