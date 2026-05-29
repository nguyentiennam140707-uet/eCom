package com.build.ecom.Controllers.Client.Seller;

import com.build.ecom.Models.Seller.Auction;
import com.build.ecom.Services.ServiceProvider;
import com.build.ecom.Services.SessionService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

public class RevenueController implements Initializable {

    @FXML private Label statTotalRevenue, statSoldCount, statAveragePrice, statMaxPrice;
    @FXML private TextField revenueSearchField;
    @FXML private TableView<Auction> revenueTable;
    @FXML private TableColumn<Auction, String> colRevId, colRevName, colRevWinner, colRevStartPrice, colRevPrice, colRevDate;

    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));
    private List<Auction> soldAuctions = new ArrayList<>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupColumns();
        loadRevenueData();

        // Setup live search filter
        if (revenueSearchField != null) {
            revenueSearchField.textProperty().addListener((obs, oldVal, newVal) -> filterTable(newVal));
        }
    }

    private void setupColumns() {
        colRevId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colRevName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getProductName()));
        colRevWinner.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getWinnerName() != null ? d.getValue().getWinnerName() : "—"));
        colRevStartPrice.setCellValueFactory(d -> new SimpleStringProperty(
                fmt.format((long) d.getValue().getStartingPrice()) + "đ"));
        colRevPrice.setCellValueFactory(d -> new SimpleStringProperty(
                fmt.format((long) d.getValue().getCurrentPrice()) + "đ"));
        colRevDate.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEndTime() != null
                        ? d.getValue().getEndTime().toString().replace("T", " ")
                        : "—"));
    }

    private void loadRevenueData() {
        if (SessionService.getCurrentUser() == null) return;

        new Thread(() -> {
            try {
                int sellerId = SessionService.getCurrentUser().getId();
                // Get all sold auctions for this seller (status = SOLD)
                List<Auction> list = ServiceProvider.getProductService().getAuctionsBySellerAndStatus(sellerId, "SOLD");
                soldAuctions = list;

                // Calculate stats
                double totalRev = list.stream().mapToDouble(Auction::getCurrentPrice).sum();
                int soldCount = list.size();
                double averagePrice = soldCount > 0 ? totalRev / soldCount : 0;
                double maxPrice = list.stream().mapToDouble(Auction::getCurrentPrice).max().orElse(0);

                javafx.application.Platform.runLater(() -> {
                    statTotalRevenue.setText(fmt.format((long) totalRev) + "đ");
                    statSoldCount.setText(String.valueOf(soldCount));
                    statAveragePrice.setText(fmt.format((long) averagePrice) + "đ");
                    statMaxPrice.setText(fmt.format((long) maxPrice) + "đ");

                    revenueTable.setItems(FXCollections.observableArrayList(list));
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void filterTable(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            revenueTable.setItems(FXCollections.observableArrayList(soldAuctions));
            return;
        }

        String lower = keyword.toLowerCase();
        List<Auction> filtered = soldAuctions.stream()
                .filter(a -> a.getProductName() != null && a.getProductName().toLowerCase().contains(lower))
                .toList();

        revenueTable.setItems(FXCollections.observableArrayList(filtered));
    }
}
