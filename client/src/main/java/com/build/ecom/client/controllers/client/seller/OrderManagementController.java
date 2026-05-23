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

public class OrderManagementController implements Initializable {
    @FXML private TableView<Map<String, Object>> ordersTable;
    @FXML private TableColumn<Map<String, Object>, String> colOrderId, colOrderProduct,
            colOrderBuyer, colOrderPrice, colOrderDate, colOrderStatus, colOrderAction;
    @FXML private TextField orderSearchField;
    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));
    private final ClientServiceProxy service = ClientApp.getService();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupColumns();
        filterAll();
    }

    private void setupColumns() {
        colOrderId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("id"))));
        colOrderProduct.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("productName")));
        colOrderBuyer.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().get("winnerName") != null ? (String) d.getValue().get("winnerName") : "—"));
        colOrderPrice.setCellValueFactory(d -> new SimpleStringProperty(
                fmt.format(((Number) d.getValue().get("currentPrice")).longValue()) + "đ"));
        colOrderDate.setCellValueFactory(d -> new SimpleStringProperty(
                (String) d.getValue().getOrDefault("endTime", "—")));
        colOrderStatus.setCellValueFactory(d -> new SimpleStringProperty(
                translateStatus((String) d.getValue().get("status"))));
    }

    @FXML public void filterAll() { loadOrders("ALL"); }
    @FXML public void filterPending() { loadOrders("FINISHED"); }
    @FXML public void filterProcessing() { loadOrders("ACTIVE"); }
    @FXML public void filterDelivered() { loadOrders("PAID"); }
    @FXML public void filterCancelled() { loadOrders("CANCELLED"); }

    private void loadOrders(String status) {
        SessionStore session = SessionStore.getInstance();
        if (!session.isLoggedIn()) return;
        String search = orderSearchField != null ? orderSearchField.getText() : "";
        new Thread(() -> {
            try {
                Response r = service.getSellerAuctions(session.getUserId(), status);
                if (r.isSuccess()) {
                    @SuppressWarnings("unchecked") List<Map<String, Object>> list = (List<Map<String, Object>>) r.getData();
                    if (!search.isBlank()) {
                        String low = search.toLowerCase();
                        list = list.stream().filter(a -> ((String) a.get("productName")).toLowerCase().contains(low)).toList();
                    }
                    List<Map<String, Object>> finalList = list;
                    Platform.runLater(() -> ordersTable.setItems(FXCollections.observableArrayList(finalList)));
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private String translateStatus(String s) {
        return switch (s == null ? "" : s) {
            case "ACTIVE" -> "⏳ Chờ thanh toán";
            case "FINISHED" -> "✅ Đã giao";
            case "CANCELLED" -> "❌ Đã hủy";
            default -> s;
        };
    }
}