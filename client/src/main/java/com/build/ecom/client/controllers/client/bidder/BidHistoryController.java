package com.build.ecom.client.controllers.client.bidder;

import com.build.ecom.client.ClientApp;
import com.build.ecom.client.service.ClientServiceProxy;
import com.build.ecom.client.session.SessionStore;
import com.build.ecom.common.dto.Response;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import java.net.URL;
import java.text.NumberFormat;
import java.util.*;

public class BidHistoryController implements Initializable {
    @FXML private TableView<Map<String, Object>> bidHistoryTable;
    @FXML private TableColumn<Map<String, Object>, String> colBidDate, colBidProduct, colBidAmount, colBidHighest, colBidStatus, colBidAction;
    @FXML private ComboBox<String> filterCombo;
    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));
    private final ClientServiceProxy service = ClientApp.getService();
    private final ObservableList<Map<String, Object>> masterBidList = FXCollections.observableArrayList();
    private FilteredList<Map<String, Object>> filteredBidList;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        filterCombo.getItems().addAll("Tất cả", "Đang dẫn đầu", "Bị vượt qua");
        filterCombo.getSelectionModel().selectFirst();
        filteredBidList = new FilteredList<>(masterBidList, b -> true);
        bidHistoryTable.setItems(filteredBidList);
        filterCombo.valueProperty().addListener((obs, o, n) -> applyFilter(n));
        setupColumns();
        loadBids();
    }

    private void applyFilter(String f) {
        if (f == null) return;
        filteredBidList.setPredicate(b -> switch (f) {
            case "Đang dẫn đầu" -> Boolean.TRUE.equals(b.get("isWinning"));
            case "Bị vượt qua" -> !Boolean.TRUE.equals(b.get("isWinning"));
            default -> true;
        });
    }

    private void setupColumns() {
        colBidDate.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().getOrDefault("bidTime", "—")));
        colBidProduct.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("productName")));
        colBidAmount.setCellValueFactory(d -> new SimpleStringProperty(fmt.format(((Number) d.getValue().get("amount")).longValue()) + "đ"));
        colBidHighest.setCellValueFactory(d -> new SimpleStringProperty(Boolean.TRUE.equals(d.getValue().get("isWinning")) ? "\uD83C\uDFC6 " + fmt.format(((Number) d.getValue().get("amount")).longValue()) + "đ" : "—"));
        colBidStatus.setCellValueFactory(d -> new SimpleStringProperty(Boolean.TRUE.equals(d.getValue().get("isWinning")) ? "\uD83D\uDFE2 Dẫn đầu" : "\uD83D\uDD34 Bị vượt"));
    }

    private void loadBids() {
        SessionStore s = SessionStore.getInstance();
        if (!s.isLoggedIn()) return;
        new Thread(() -> {
            try {
                Response r = service.getBidsByBidder(s.getUserId());
                if (r.isSuccess()) {
                    @SuppressWarnings("unchecked") List<Map<String, Object>> bids = (List<Map<String, Object>>) r.getData();
                    Platform.runLater(() -> { masterBidList.setAll(bids); applyFilter(filterCombo.getValue()); });
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }
}