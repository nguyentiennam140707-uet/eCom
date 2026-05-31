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

public class MyListingsController implements Initializable {

    @FXML private TableView<Auction> listingsTable;
    @FXML private TableColumn<Auction, String> colListId, colListName, colListStart,
            colListCurrent, colListBids, colListEnd, colListStatus, colListActions;

    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));
    private List<Auction> allAuctions;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupColumns();
        filterAll();
    }

    private void setupColumns() {
        colListId.setCellValueFactory(d ->
                new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colListName.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getProductName()));
        colListStart.setCellValueFactory(d ->
                new SimpleStringProperty(fmt.format((long) d.getValue().getStartingPrice()) + "đ"));
        colListCurrent.setCellValueFactory(d ->
                new SimpleStringProperty(fmt.format((long) d.getValue().getCurrentPrice()) + "đ"));
        colListBids.setCellValueFactory(d ->
                new SimpleStringProperty(d.getValue().getBidCount() + " lượt"));
        colListEnd.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEndTime() != null
                        ? d.getValue().getEndTime().toString().replace("T", " ")
                        : "—"));
        colListStatus.setCellValueFactory(d ->
                new SimpleStringProperty(translateStatus(d.getValue().getStatus())));
        colListActions.setCellFactory(col -> new TableCell<>() {
            private final Button edit = new Button("Sửa");
            private final Button del  = new Button("Hủy");
            {
                edit.getStyleClass().add("admin-action-btn");
                del.getStyleClass().add("admin-delete-btn");
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : new javafx.scene.layout.HBox(6, edit, del));
            }
        });
    }

    @FXML public void filterAll()    { loadListings("ALL"); }
    @FXML public void filterActive() { loadListings("ACTIVE"); }
    @FXML public void filterEnded()  { loadListings("ENDED"); }
    @FXML public void filterSold()   { loadListings("SOLD"); }

    @FXML
    public void showCreateAuction() {
        // navigate to create — handled via SellerController
    }

    private void loadListings(String status) {
        if (SessionService.getCurrentUser() == null) return;
        new Thread(() -> {
            try {
                int sellerId = SessionService.getCurrentUser().getId();
                List<Auction> list = ServiceProvider.getProductService().getAuctionsBySellerAndStatus(sellerId, status);
                javafx.application.Platform.runLater(() ->
                        listingsTable.setItems(FXCollections.observableArrayList(list)));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private String translateStatus(String s) {
        return switch (s == null ? "" : s) {
            case "ACTIVE"    -> "🟢 Đang diễn ra";
            case "ENDED"     -> "⚫ Kết thúc";
            case "SOLD"      -> "✅ Đã bán";
            case "CANCELLED" -> "❌ Đã hủy";
            default -> s;
        };
    }
}
