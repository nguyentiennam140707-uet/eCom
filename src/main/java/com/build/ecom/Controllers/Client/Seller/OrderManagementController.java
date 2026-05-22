package com.build.ecom.Controllers.Client.Seller;

import com.build.ecom.server.DatabaseManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class OrderManagementController {

    @FXML private TableView<String[]> tblOrders;
    @FXML private TableColumn<String[], String> colId;
    @FXML private TableColumn<String[], String> colProduct;
    @FXML private TableColumn<String[], String> colBuyer;
    @FXML private TableColumn<String[], String> colPrice;
    @FXML private TableColumn<String[], String> colAddress;
    @FXML private TableColumn<String[], String> colPhone;
    @FXML private TableColumn<String[], String> colStatus;
    @FXML private TableColumn<String[], String> colDate;
    @FXML private Label lblTotal;

    private String sellerUsername = "seller1";

    @FXML
    public void initialize() {
        setupTable();
        loadOrders();
    }

    private void setupTable() {
        colId.setCellValueFactory(d      -> new javafx.beans.property.SimpleStringProperty(d.getValue()[0]));
        colProduct.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[1]));
        colBuyer.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[2]));
        colPrice.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(
                String.format("%,.0f VNĐ", Double.parseDouble(d.getValue()[3]))));
        colAddress.setCellValueFactory(d -> new javafx.beans.property.SimpleStringProperty(d.getValue()[4]));
        colPhone.setCellValueFactory(d   -> new javafx.beans.property.SimpleStringProperty(d.getValue()[5]));
        colStatus.setCellValueFactory(d  -> new javafx.beans.property.SimpleStringProperty(d.getValue()[6]));
        colDate.setCellValueFactory(d    -> new javafx.beans.property.SimpleStringProperty(d.getValue()[7]));
    }

    private void loadOrders() {
        var list = DatabaseManager.getOrdersBySeller(sellerUsername);
        tblOrders.setItems(FXCollections.observableArrayList(list));
        lblTotal.setText("Tổng số đơn hàng: " + list.size());
    }

    @FXML
    public void onMarkCompleted() {
        String[] row = tblOrders.getSelectionModel().getSelectedItem();
        if (row == null) { alert("Chọn đơn hàng trước!"); return; }
        DatabaseManager.updateOrderStatus(Integer.parseInt(row[0]), "COMPLETED");
        loadOrders();
    }

    @FXML
    public void onMarkCancelled() {
        String[] row = tblOrders.getSelectionModel().getSelectedItem();
        if (row == null) { alert("Chọn đơn hàng trước!"); return; }
        DatabaseManager.updateOrderStatus(Integer.parseInt(row[0]), "CANCELLED");
        loadOrders();
    }

    @FXML
    public void onRefresh() { loadOrders(); }

    private void alert(String msg) {
        new Alert(Alert.AlertType.WARNING, msg).showAndWait();
    }

    public void setSellerUsername(String username) {
        this.sellerUsername = username;
        loadOrders();
    }
}
