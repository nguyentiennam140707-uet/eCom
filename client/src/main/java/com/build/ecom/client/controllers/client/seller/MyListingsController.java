package com.build.ecom.client.controllers.client.seller;

import com.build.ecom.client.ClientApp;
import com.build.ecom.client.service.ClientServiceProxy;
import com.build.ecom.client.session.SessionStore;
import com.build.ecom.common.dto.Response;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import java.net.URL;
import java.text.NumberFormat;
import java.util.*;

public class MyListingsController implements Initializable {
    @FXML private TableView<Map<String, Object>> listingsTable;
    @FXML private TableColumn<Map<String, Object>, String> colListId, colListName, colListStart,
            colListCurrent, colListBids, colListEnd, colListStatus, colListActions;
    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));
    private final ClientServiceProxy service = ClientApp.getService();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupColumns();
        filterAll();
    }

    private void setupColumns() {
        colListId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("id"))));
        colListName.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("productName")));
        colListStart.setCellValueFactory(d -> new SimpleStringProperty(fmt.format(((Number) d.getValue().get("startingPrice")).longValue()) + "đ"));
        colListCurrent.setCellValueFactory(d -> new SimpleStringProperty(fmt.format(((Number) d.getValue().get("currentPrice")).longValue()) + "đ"));
        colListBids.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().get("bidCount") + " lượt"));
        colListEnd.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().getOrDefault("endTime", "—")));
        colListStatus.setCellValueFactory(d -> new SimpleStringProperty(translateStatus((String) d.getValue().get("status"))));
    }

    @FXML public void filterAll() { loadListings("ALL"); }
    @FXML public void filterActive() { loadListings("ACTIVE"); }
    @FXML public void filterEnded() { loadListings("FINISHED"); }
    @FXML public void filterSold() { loadListings("FINISHED"); }

    @FXML
    public void showCreateAuction() {
        // Navigate về SellerController.showCreateAuction()
        try {
            javafx.scene.layout.StackPane content = (javafx.scene.layout.StackPane)
                    listingsTable.getScene().getRoot().lookup("#sellerContent");
            if (content != null) {
                javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                        getClass().getResource("/Fxml/Client/Seller/CreateAuctionController.fxml"));
                javafx.scene.Node view = loader.load();
                content.getChildren().setAll(view);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadListings(String status) {
        SessionStore session = SessionStore.getInstance();
        if (!session.isLoggedIn()) return;
        new Thread(() -> {
            try {
                Response r = service.getSellerAuctions(session.getUserId(), status);
                if (r.isSuccess()) {
                    @SuppressWarnings("unchecked") List<Map<String, Object>> list = (List<Map<String, Object>>) r.getData();
                    Platform.runLater(() -> listingsTable.setItems(FXCollections.observableArrayList(list)));
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private String translateStatus(String s) {
        return switch (s == null ? "" : s) {
            case "ACTIVE" -> "\uD83D\uDFE2 Đang diễn ra";
            case "FINISHED" -> "\u2705 Đã bán";
            case "CANCELLED" -> "❌ Đã hủy";
            default -> s;
        };
    }
}