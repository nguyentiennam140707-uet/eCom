package com.build.ecom.Controllers.Client.Bidder;

import com.build.ecom.server.DatabaseManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import java.util.List;

public class WatchlistController {

    @FXML private TableView<String[]> tblWatchlist;
    @FXML private TableColumn<String[], String> colName;
    @FXML private TableColumn<String[], String> colPrice;
    @FXML private TableColumn<String[], String> colHighestBidder;
    @FXML private TableColumn<String[], String> colAddedAt;
    @FXML private Label lblEmpty;

    // Truyền username vào sau khi đăng nhập (tạm thời lấy mặc định là bidder1)
    private String currentUsername = "bidder1";

    @FXML
    public void initialize() {
        setupTable();
        loadWatchlist();
    }

    private void setupTable() {
        colName.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(data.getValue()[1]));
        colPrice.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(
                String.format("%,.0f VNĐ", Double.parseDouble(data.getValue()[2]))));
        colHighestBidder.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(data.getValue()[3]));
        colAddedAt.setCellValueFactory(data ->
            new javafx.beans.property.SimpleStringProperty(data.getValue()[4]));
    }

    private void loadWatchlist() {
        List<String[]> data = DatabaseManager.getWatchlist(currentUsername);
        if (data.isEmpty()) {
            tblWatchlist.setVisible(false);
            lblEmpty.setVisible(true);
        } else {
            tblWatchlist.setVisible(true);
            lblEmpty.setVisible(false);
            tblWatchlist.setItems(FXCollections.observableArrayList(data));
        }
    }

    @FXML
    public void onRemoveSelected() {
        String[] selected = tblWatchlist.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Vui lòng chọn sản phẩm để xóa.").showAndWait();
            return;
        }
        int productId = Integer.parseInt(selected[0]);
        DatabaseManager.removeFromWatchlist(currentUsername, productId);
        loadWatchlist(); // Refresh
    }

    @FXML
    public void onRefresh() {
        loadWatchlist();
    }

    public void setCurrentUsername(String username) {
        this.currentUsername = username;
        loadWatchlist();
    }
}
