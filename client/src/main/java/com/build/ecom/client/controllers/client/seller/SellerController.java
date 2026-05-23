package com.build.ecom.client.controllers.client.seller;

import com.build.ecom.client.ClientApp;
import com.build.ecom.client.service.ClientServiceProxy;
import com.build.ecom.client.session.SessionStore;
import com.build.ecom.common.dto.Response;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.text.NumberFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Seller dashboard controller phía client socket.
 */
public class SellerController implements Initializable {

    @FXML private StackPane sellerContent;
    @FXML private Label statListing, statActive, statSold, statRevenue;

    @FXML private TableView<Map<String, Object>> recentOrdersTable;
    @FXML private TableColumn<Map<String, Object>, String> colOrdId, colOrdProduct,
            colOrdBuyer, colOrdPrice, colOrdStatus;

    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));
    private final ClientServiceProxy service = ClientApp.getService();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupTable();
        loadDashboard();
    }

    private void setupTable() {
        colOrdId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("id"))));
        colOrdProduct.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("productName")));
        colOrdBuyer.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().get("winnerName") != null ? (String) d.getValue().get("winnerName") : "—"));
        colOrdPrice.setCellValueFactory(d -> new SimpleStringProperty(
                fmt.format(((Number) d.getValue().get("currentPrice")).longValue()) + "đ"));
        colOrdStatus.setCellValueFactory(d -> new SimpleStringProperty(
                translateStatus((String) d.getValue().get("status"))));
    }

    private void loadDashboard() {
        SessionStore session = SessionStore.getInstance();
        if (!session.isLoggedIn()) return;

        new Thread(() -> {
            try {
                int sellerId = session.getUserId();
                Response resp = service.getSellerAuctions(sellerId, "ALL");
                if (!resp.isSuccess()) return;

                @SuppressWarnings("unchecked")
                List<Map<String, Object>> all = (List<Map<String, Object>>) resp.getData();

                long active = all.stream().filter(a -> "ACTIVE".equals(a.get("status"))).count();
                long sold = all.stream().filter(a -> "FINISHED".equals(a.get("status"))).count();
                double revenue = all.stream()
                        .filter(a -> "FINISHED".equals(a.get("status")))
                        .mapToDouble(a -> ((Number) a.get("currentPrice")).doubleValue())
                        .sum();

                Platform.runLater(() -> {
                    statListing.setText(String.valueOf(all.size()));
                    statActive.setText(String.valueOf(active));
                    statSold.setText(String.valueOf(sold));
                    statRevenue.setText(fmt.format((long) revenue) + "đ");
                    recentOrdersTable.setItems(FXCollections.observableArrayList(
                            all.subList(0, Math.min(all.size(), 10))));
                });
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    @FXML private VBox dashboardContent;
    @FXML private Button btnDashboard, btnCreateAuction, btnMyListings, btnOrders, btnRevenue;

    @FXML public void showDashboard() {
        sellerContent.getChildren().setAll(dashboardContent);
        loadDashboard();
        setActive(btnDashboard);
    }
    @FXML public void showCreateAuction() { loadContent("/Fxml/Client/Seller/CreateAuctionController.fxml"); setActive(btnCreateAuction); }
    @FXML public void showMyListings() { loadContent("/Fxml/Client/Seller/MyListingsController.fxml"); setActive(btnMyListings); }
    @FXML public void showOrderManagement() { loadContent("/Fxml/Client/Seller/OrderManagementController.fxml"); setActive(btnOrders); }
    @FXML public void showRevenue() { loadContent("/Fxml/Client/Seller/MyListingsController.fxml"); setActive(btnRevenue); }

    private void setActive(Button btn) {
        for (Button b : new Button[]{btnDashboard, btnCreateAuction, btnMyListings, btnOrders, btnRevenue}) {
            if (b != null) b.getStyleClass().remove("sidebar-btn-active");
        }
        if (btn != null) btn.getStyleClass().add("sidebar-btn-active");
    }

    private void loadContent(String fxmlPath) {
        try {
            URL resource = getClass().getResource(fxmlPath);
            if (resource == null) {
                System.err.println("[SELLER] FXML not found: " + fxmlPath);
                Label error = new Label("❌ Không tìm thấy trang: " + fxmlPath);
                error.setStyle("-fx-font-size:14px; -fx-text-fill:#e74c3c; -fx-padding:40;");
                sellerContent.getChildren().setAll(error);
                return;
            }
            Node view = FXMLLoader.load(resource);
            sellerContent.getChildren().setAll(view);
        } catch (Exception e) {
            e.printStackTrace();
            Label error = new Label("❌ Lỗi tải trang: " + e.getMessage());
            error.setStyle("-fx-font-size:14px; -fx-text-fill:#e74c3c; -fx-padding:40;");
            sellerContent.getChildren().setAll(error);
        }
    }

    private String translateStatus(String s) {
        return switch (s == null ? "" : s) {
            case "ACTIVE" -> "\uD83D\uDFE2 Đang diễn ra";
            case "ENDED", "FINISHED" -> "\u2705 Đã bán";
            case "CANCELLED" -> "❌ Đã hủy";
            default -> s;
        };
    }
}