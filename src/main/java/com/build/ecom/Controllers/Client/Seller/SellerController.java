package com.build.ecom.Controllers.Client.Seller;

import com.build.ecom.Models.Seller.Auction;
import com.build.ecom.Services.ServiceProvider;
import com.build.ecom.Services.SessionService;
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
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

public class SellerController implements Initializable {

    @FXML private StackPane sellerContent;

    // Dashboard stats
    @FXML private Label statListing, statActive, statSold, statRevenue;

    // Recent orders table
    @FXML private TableView<Auction> recentOrdersTable;
    @FXML private TableColumn<Auction, String> colOrdId, colOrdProduct,
            colOrdBuyer, colOrdPrice, colOrdStatus;

    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupTable();
        loadDashboard();
    }

    private void setupTable() {
        colOrdId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colOrdProduct.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getProductName()));
        colOrdBuyer.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getWinnerName() != null ? d.getValue().getWinnerName() : "—"));
        colOrdPrice.setCellValueFactory(d ->
                new SimpleStringProperty(fmt.format((long) d.getValue().getCurrentPrice()) + "đ"));
        colOrdStatus.setCellValueFactory(d -> new SimpleStringProperty(
                translateStatus(d.getValue().getStatus())));
    }

    private void loadDashboard() {
        if (SessionService.getCurrentUser() == null) return;
        new Thread(() -> {
            try {
                int sellerId = SessionService.getCurrentUser().getId();
                List<Auction> all  = ServiceProvider.getProductService().getAuctionsBySellerAndStatus(sellerId, "ALL");
                List<Auction> active = all.stream().filter(a -> "ACTIVE".equals(a.getStatus())).toList();
                // Bao gồm cả SOLD và FINISHED có winner (đã bán thành công)
                List<Auction> sold   = all.stream().filter(a -> "SOLD".equals(a.getStatus()) || ("FINISHED".equals(a.getStatus()) && a.getWinnerId() != null)).toList();
                double revenue = sold.stream().mapToDouble(Auction::getCurrentPrice).sum();

                javafx.application.Platform.runLater(() -> {
                    statListing.setText(String.valueOf(all.size()));
                    statActive.setText(String.valueOf(active.size()));
                    statSold.setText(String.valueOf(sold.size()));
                    statRevenue.setText(fmt.format((long) revenue) + "đ");
                    recentOrdersTable.setItems(FXCollections.observableArrayList(
                            all.subList(0, Math.min(all.size(), 10))));
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    @FXML private VBox dashboardContent;
    @FXML private Button btnDashboard, btnCreateAuction, btnMyListings, btnOrders, btnRevenue;

    // ---- Sidebar navigation ----
    @FXML public void showDashboard()       {
        if (!sellerContent.getChildren().contains(dashboardContent)) {
            sellerContent.getChildren().setAll(dashboardContent);
        }
        loadDashboard();
        setActive(btnDashboard);
    }
    @FXML public void showCreateAuction()   { loadContent("/Fxml/Client/Seller/CreateAuctionController.fxml"); setActive(btnCreateAuction); }
    @FXML public void showMyListings()      { loadContent("/Fxml/Client/Seller/MyListingsController.fxml"); setActive(btnMyListings); }
    @FXML public void showOrderManagement() { loadContent("/Fxml/Client/Seller/OrderManagementController.fxml"); setActive(btnOrders); }
    @FXML public void showRevenue()         { loadContent("/Fxml/Client/Seller/RevenueView.fxml"); setActive(btnRevenue); }

    private void setActive(Button btn) {
        btnDashboard.getStyleClass().remove("sidebar-btn-active");
        btnCreateAuction.getStyleClass().remove("sidebar-btn-active");
        btnMyListings.getStyleClass().remove("sidebar-btn-active");
        btnOrders.getStyleClass().remove("sidebar-btn-active");
        btnRevenue.getStyleClass().remove("sidebar-btn-active");
        btn.getStyleClass().add("sidebar-btn-active");
    }

    private void loadContent(String fxmlPath) {
        try {
            Node view = FXMLLoader.load(getClass().getResource(fxmlPath));
            sellerContent.getChildren().setAll(view);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String translateStatus(String s) {
        return switch (s == null ? "" : s) {
            case "ACTIVE"    -> "🟢 Đang diễn ra";
            case "ENDED"     -> "⚫ Kết thúc";
            case "SOLD"      -> "✅ Đã bán";
            case "FINISHED"  -> "✅ Đã bán";
            case "CANCELLED" -> "❌ Đã hủy";
            default -> s;
        };
    }
}
