package com.build.ecom.Controllers.Client.Bidder;

import com.build.ecom.Models.Model;
import com.build.ecom.Models.Model.BidEntry;
import com.build.ecom.Utils.MoneyUtils;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.paint.Color;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Controller hiển thị lịch sử đấu giá dạng bảng.
 * Yêu cầu 3.1.3 – Tham gia đấu giá.
 */
public class BidHistoryController implements Initializable {

    @FXML private TableView<BidEntry>          tableHistory;
    @FXML private TableColumn<BidEntry, String> colTime;
    @FXML private TableColumn<BidEntry, String> colBidder;
    @FXML private TableColumn<BidEntry, String> colAmount;
    @FXML private TableColumn<BidEntry, String> colStatus;
    @FXML private Label lblSummary;

    private final Model model = Model.getInstance();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        setupColumns();
        tableHistory.setItems(model.getBidHistory());
        bindSummary();
    }

    private void setupColumns() {
        colTime.setCellValueFactory(c ->
            new javafx.beans.property.SimpleStringProperty(c.getValue().getTimeStr()));

        colBidder.setCellValueFactory(c ->
            new javafx.beans.property.SimpleStringProperty(c.getValue().getBidderName()));

        colAmount.setCellValueFactory(c ->
            new javafx.beans.property.SimpleStringProperty(c.getValue().getAmountFormatted()));

        colStatus.setCellValueFactory(c ->
            new javafx.beans.property.SimpleStringProperty(
                c.getValue().isValid() ? "✔ Hợp lệ" : "✘ Từ chối"));

        // Tô màu hàng
        tableHistory.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(BidEntry bid, boolean empty) {
                super.updateItem(bid, empty);
                if (empty || bid == null) { setStyle(""); return; }
                if (!bid.isValid()) {
                    setStyle("-fx-background-color:#2e1a1a;");
                } else if (getIndex() == tableHistory.getItems().size() - 1) {
                    setStyle("-fx-background-color:#1a2e1a;"); // người dẫn đầu
                } else {
                    setStyle("");
                }
            }
        });
    }

    private void bindSummary() {
        model.getBidHistory().addListener((javafx.collections.ListChangeListener<BidEntry>) c -> {
            lblSummary.setText(
                "Tổng: " + model.getTotalBids() + " lượt | "
                + model.getTotalBidders() + " người | "
                + "Cao nhất: " + MoneyUtils.format(model.getCurrentPrice())
            );
        });
        // Hiện ngay lần đầu
        lblSummary.setText(
            "Tổng: " + model.getTotalBids() + " lượt | "
            + model.getTotalBidders() + " người | "
            + "Cao nhất: " + MoneyUtils.format(model.getCurrentPrice())
        );
    }
}
