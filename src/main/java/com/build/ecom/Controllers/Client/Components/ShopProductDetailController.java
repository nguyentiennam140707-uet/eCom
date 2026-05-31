package com.build.ecom.Controllers.Client.Components;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;

public class ShopProductDetailController {

    @FXML
    private ImageView mainImageView;

    @FXML
    private Label mainEmojiLabel;

    @FXML
    private Label productNameLabel;

    @FXML
    private TextField quantityField;

    @FXML
    public void initialize() {
        // Initialize logic for the shop product detail
    }

    @FXML
    private void handleDecreaseQty() {
        try {
            int currentQty = Integer.parseInt(quantityField.getText());
            if (currentQty > 1) {
                quantityField.setText(String.valueOf(currentQty - 1));
            }
        } catch (NumberFormatException e) {
            quantityField.setText("1");
        }
    }

    @FXML
    private void handleIncreaseQty() {
        try {
            int currentQty = Integer.parseInt(quantityField.getText());
            quantityField.setText(String.valueOf(currentQty + 1));
        } catch (NumberFormatException e) {
            quantityField.setText("1");
        }
    }

    @FXML
    private void handleAddToCart() {
        System.out.println("Added to cart from detail. Quantity: " + quantityField.getText());
    }

    @FXML
    private void handleBuyNow() {
        System.out.println("Buy now clicked. Quantity: " + quantityField.getText());
    }
}
