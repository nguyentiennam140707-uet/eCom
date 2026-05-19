package com.build.ecom.client.controllers.client.bidder;

import com.build.ecom.client.ClientApp;
import com.build.ecom.client.service.ClientServiceProxy;
import com.build.ecom.common.dto.Response;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import java.net.URL;
import java.text.NumberFormat;
import java.util.*;

public class BrowseProductsController implements Initializable {
    @FXML private FlowPane productGrid;
    private final ClientServiceProxy service = ClientApp.getService();
    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        loadProducts();
    }

    private void loadProducts() {
        new Thread(() -> {
            try {
                Response r = service.getActiveAuctions();
                if (r.isSuccess()) {
                    @SuppressWarnings("unchecked") List<Map<String, Object>> auctions = (List<Map<String, Object>>) r.getData();
                    Platform.runLater(() -> {
                        productGrid.getChildren().clear();
                        for (Map<String, Object> a : auctions) {
                            productGrid.getChildren().add(createCard(a));
                        }
                    });
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private VBox createCard(Map<String, Object> auction) {
        VBox card = new VBox(8);
        card.getStyleClass().add("product-card");
        card.setPrefWidth(220);
        String category = (String) auction.getOrDefault("category", "");
        String emoji = switch (category) {
            case "Điện tử" -> "\uD83D\uDCF1";
            case "Thời trang" -> "\uD83D\uDC57";
            case "Đồ gia dụng" -> "\uD83C\uDFE0";
            case "Xe cộ" -> "\uD83D\uDE97";
            case "Game & Hobby" -> "\uD83C\uDFAE";
            default -> "\uD83D\uDCE6";
        };
        Label icon = new Label(emoji);
        icon.setStyle("-fx-font-size: 36px;");
        Label name = new Label((String) auction.get("productName"));
        name.getStyleClass().add("product-name");
        Label price = new Label(fmt.format(((Number) auction.get("currentPrice")).longValue()) + "đ");
        price.getStyleClass().add("product-price");
        Label bids = new Label(auction.get("bidCount") + " lượt đấu giá");
        bids.getStyleClass().add("muted-label");
        card.getChildren().addAll(icon, name, price, bids);
        return card;
    }
}