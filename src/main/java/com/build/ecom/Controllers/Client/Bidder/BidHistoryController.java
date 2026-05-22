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
            colBidAmount, colBidHighest, colBidStatus, colBidAction;
    @FXML private ComboBox<String> filterCombo;

    private final NumberFormat   fmt  = NumberFormat.getInstance(new Locale("vi", "VN"));
    private final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ObservableList<Bid> masterBidList = FXCollections.observableArrayList();
    private FilteredList<Bid> filteredBidList;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        filterCombo.getItems().addAll("Tất cả", "Đang dẫn đầu", "Bị vượt qua", "Đã thắng");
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
            switch (filter) {
                case "Đang dẫn đầu":
                case "Đã thắng":
                    return b.isWinning();
                case "Bị vượt qua":
                    return !b.isWinning();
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
                new SimpleStringProperty(d.getValue().isWinning() ? "🏆 " + fmt.format((long) d.getValue().getAmount()) + "đ" : "—"));
        colBidStatus.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().isWinning() ? "🟢 Dẫn đầu" : "🔴 Bị vượt"));
        colBidAction.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("Đặt lại");
            {
                btn.getStyleClass().add("admin-action-btn");
                btn.setOnAction(e -> {
                    Bid b = getTableView().getItems().get(getIndex());
                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Thông báo");
                    alert.setHeaderText(null);
                    alert.setContentText("Bạn muốn đặt lại giá cho sản phẩm:\n" + b.getProductName() + "\n\n(Tính năng chuyển hướng đang được cập nhật)");
                    alert.showAndWait();
                });
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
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
