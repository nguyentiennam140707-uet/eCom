package com.build.ecom.Controllers.Client.Bidder;

import com.build.ecom.Models.Bidder.Bid;
import com.build.ecom.Services.ServiceProvider;
import com.build.ecom.Services.SessionService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

public class BidHistoryController implements Initializable {

    @FXML private TableView<Bid> bidHistoryTable;
    @FXML private TableColumn<Bid, String> colBidDate, colBidProduct,
            colBidAmount, colBidHighest, colBidStatus;
    @FXML private ComboBox<String> filterCombo;
 
    private final NumberFormat   fmt  = NumberFormat.getInstance(new Locale("vi", "VN"));
    private final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
 
    private final ObservableList<Bid> masterBidList = FXCollections.observableArrayList();
    private FilteredList<Bid> filteredBidList;
 
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        filterCombo.getItems().addAll("Tất cả", "Đang dẫn đầu", "Bị vượt qua");
        filterCombo.getSelectionModel().selectFirst();
 
        filteredBidList = new FilteredList<>(masterBidList, b -> true);
        bidHistoryTable.setItems(filteredBidList);
 
        filterCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            applyFilter(newVal);
        });
 
        setupColumns();
        loadBids();
    }
 
    private void applyFilter(String filter) {
        if (filter == null) return;
        filteredBidList.setPredicate(b -> {
            boolean isLeading = b.getAmount() >= b.getAuctionCurrentPrice();
            switch (filter) {
                case "Đang dẫn đầu":
                    return isLeading;
                case "Bị vượt qua":
                    return !isLeading;
                case "Tất cả":
                default:
                    return true;
            }
        });
    }
 
    private void setupColumns() {
        colBidDate.setCellValueFactory(d -> {
            Bid b = d.getValue();
            String time = b.getBidTime() != null ? b.getBidTime().format(dtf) : "—";
            return new SimpleStringProperty(time);
        });
        colBidProduct.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getProductName()));
        colBidAmount.setCellValueFactory(d ->
                new SimpleStringProperty(fmt.format((long) d.getValue().getAmount()) + "đ"));
        colBidHighest.setCellValueFactory(d ->
                new SimpleStringProperty(fmt.format((long) d.getValue().getAuctionCurrentPrice()) + "đ"));
        colBidStatus.setCellValueFactory(d -> {
            Bid b = d.getValue();
            boolean isLeading = b.getAmount() >= b.getAuctionCurrentPrice();
            return new SimpleStringProperty(isLeading ? "🏆 Dẫn đầu" : "🔴 Bị vượt");
        });
    }
 
    private void loadBids() {
        if (SessionService.getCurrentUser() == null) return;
        new Thread(() -> {
            try {
                List<Bid> bids = ServiceProvider.getBidService().getBidsByBidder(SessionService.getCurrentUser().getId());
                javafx.application.Platform.runLater(() -> {
                    masterBidList.setAll(bids);
                    applyFilter(filterCombo.getValue());
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
}
