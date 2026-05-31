package com.build.ecom.Controllers.Client;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.TilePane;

public class ShopProductListingController {

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> sortComboBox;

    @FXML
    private TilePane productGrid;

    @FXML
    public void initialize() {
        // Initialize logic for the shop product listing
        sortComboBox.getItems().addAll("Mới nhất", "Bán chạy", "Giá: Thấp đến Cao", "Giá: Cao đến Thấp");
        sortComboBox.getSelectionModel().selectFirst();
    }

}
