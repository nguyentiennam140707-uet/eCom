package com.build.ecom.Controllers.Client.Components;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;

public class ShopProductCardController {

    @FXML
    private ImageView productImageView;

    @FXML
    private Label emojiLabel;

    @FXML
    private Label stockBadge;

    @FXML
    private Label productNameLabel;

    @FXML
    private Label categoryLabel;

    @FXML
    private Label ratingLabel;

    @FXML
    private Label originalPriceLabel;

    @FXML
    private Label salePriceLabel;

    @FXML
    private Button wishlistBtn;

    @FXML
    private Button addToCartBtn;

    @FXML
    public void initialize() {
        // Initialize logic for the shop product card
    }

    @FXML
    private void handleViewDetail(MouseEvent event) {
        System.out.println("Viewing product detail...");
        // Handle navigation to ShopProductDetail
    }

    @FXML
    private void handleWishlist() {
        System.out.println("Added to wishlist.");
    }

    @FXML
    private void handleAddToCart() {
        System.out.println("Added to cart.");
    }
}
