package com.build.ecom.client.controllers.client.bidder;

import com.build.ecom.client.ClientApp;
import com.build.ecom.client.service.ClientServiceProxy;
import com.build.ecom.common.dto.Response;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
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
        Platform.runLater(() -> {
            productGrid.getChildren().clear();
            Label loading = new Label("Đang tải sản phẩm...");
            loading.setStyle("-fx-font-size:16px; -fx-text-fill:#888888; -fx-padding:40;");
            productGrid.getChildren().add(loading);
        });

        new Thread(() -> {
            try {
                Response r = service.getActiveAuctions();
                if (r.isSuccess()) {
                    @SuppressWarnings("unchecked") List<Map<String, Object>> auctions = (List<Map<String, Object>>) r.getData();
                    Platform.runLater(() -> {
                        productGrid.getChildren().clear();
                        if (auctions.isEmpty()) {
                            Label empty = new Label("📭 Hiện chưa có phiên đấu giá nào đang diễn ra.");
                            empty.setStyle("-fx-font-size:16px; -fx-text-fill:#888888; -fx-padding:40;");
                            productGrid.getChildren().add(empty);
                        } else {
                            for (Map<String, Object> a : auctions) {
                                productGrid.getChildren().add(createCard(a));
                            }
                        }
                    });
                } else {
                    Platform.runLater(() -> {
                        productGrid.getChildren().clear();
                        Label error = new Label("❌ Không thể tải danh sách: " + r.getMessage());
                        error.setStyle("-fx-font-size:14px; -fx-text-fill:#e74c3c; -fx-padding:40;");
                        productGrid.getChildren().add(error);
                    });
                }
            } catch (Exception e) {
                Platform.runLater(() -> {
                    productGrid.getChildren().clear();
                    Label error = new Label("❌ Lỗi kết nối server. Hãy đảm bảo server đang chạy.");
                    error.setStyle("-fx-font-size:14px; -fx-text-fill:#e74c3c; -fx-padding:40;");
                    productGrid.getChildren().add(error);
                });
            }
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

        // Click vào card → mở chi tiết auction
        int auctionId = ((Number) auction.get("id")).intValue();
        card.setOnMouseClicked(e -> openAuctionDetail(auctionId));

        // Hover effect
        card.setStyle(card.getStyle() + " -fx-cursor: hand;");

        return card;
    }

    /**
     * Mở màn hình chi tiết auction.
     * Load AuctionDetail.fxml và truyền auctionId vào controller.
     */
    private void openAuctionDetail(int auctionId) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/Fxml/Client/Bidder/AuctionDetail.fxml"));
            Node view = loader.load();

            // Truyền auctionId vào controller
            AuctionDetailController controller = loader.getController();
            controller.setAuctionId(auctionId);

            // Thay thế nội dung trong bidderContent StackPane
            StackPane content = (StackPane) productGrid.getScene().getRoot().lookup("#bidderContent");
            if (content != null) {
                content.getChildren().setAll(view);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}