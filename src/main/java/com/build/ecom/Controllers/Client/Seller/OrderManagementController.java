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
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

public class OrderManagementController implements Initializable {

    @FXML private TableView<Auction> ordersTable;
    @FXML private TableColumn<Auction, String> colOrderId, colOrderProduct,
            colOrderBuyer, colOrderPrice, colOrderDate, colOrderStatus, colOrderAction;
    @FXML private TextField orderSearchField;

    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));
    private List<Auction> allOrders;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupColumns();
        filterAll();
    }

    private void setupColumns() {
        colOrderId.setCellValueFactory(d ->
                new SimpleStringProperty(String.valueOf(d.getValue().getId())));

        colOrderProduct.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getProductName()));

        colOrderBuyer.setCellValueFactory(d ->
                new SimpleStringProperty(
                        d.getValue().getWinnerName() != null
                                ? d.getValue().getWinnerName()
                                : "—"));

        colOrderPrice.setCellValueFactory(d ->
                new SimpleStringProperty(
                        fmt.format((long) d.getValue().getCurrentPrice()) + "đ"));

        colOrderDate.setCellValueFactory(d ->
                new SimpleStringProperty(
                        d.getValue().getEndTime() != null
                                ? d.getValue().getEndTime().toString().replace("T", " ")
                                : "—"));

        colOrderStatus.setCellValueFactory(d ->
                new SimpleStringProperty(
                        translateStatus(d.getValue().getStatus())));

        colOrderAction.setCellFactory(col -> new TableCell<>() {
            private final Button confirmBtn = new Button("Xác nhận");

            {
                confirmBtn.getStyleClass().add("admin-action-btn");
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : confirmBtn);
            }
        });
    }

    @FXML public void filterAll()        { loadOrders("ALL"); }
    @FXML public void filterPending()    { loadOrders("ENDED"); }
    @FXML public void filterProcessing() { loadOrders("ACTIVE"); }
    @FXML public void filterDelivered()  { loadOrders("SOLD"); }
    @FXML public void filterCancelled()  { loadOrders("CANCELLED"); }

    private void loadOrders(String status) {
        if (SessionService.getCurrentUser() == null) return;

        // Lấy text search trước khi chạy thread
        String search = orderSearchField != null ? orderSearchField.getText() : "";

        new Thread(() -> {
            try {
                int sellerId = SessionService.getCurrentUser().getId();

                List<Auction> list =
                        ServiceProvider.getProductService().getAuctionsBySellerAndStatus(sellerId, status);

                List<Auction> filteredList = list;

                if (!search.isBlank()) {
                    String low = search.toLowerCase();

                    filteredList = list.stream()
                            .filter(a ->
                                    a.getProductName() != null &&
                                            a.getProductName().toLowerCase().contains(low))
                            .toList();
                }

                allOrders = filteredList;

                List<Auction> finalList = filteredList;

                javafx.application.Platform.runLater(() ->
                        ordersTable.setItems(
                                FXCollections.observableArrayList(finalList)));

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private String translateStatus(String s) {
        return switch (s == null ? "" : s) {
            case "ACTIVE"    -> "⏳ Chờ thanh toán";
            case "ENDED"     -> "🔄 Đang xử lý";
            case "SOLD"      -> "✅ Đã giao";
            case "CANCELLED" -> "❌ Đã hủy";
            default -> s;
        };
    }
}