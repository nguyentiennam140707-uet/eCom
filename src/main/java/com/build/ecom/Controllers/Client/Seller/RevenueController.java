package com.build.ecom.Controllers.Client.Seller;

import com.build.ecom.Controllers.Client.ClientController;
import com.build.ecom.Services.SessionService;
import com.build.ecom.Services.WalletService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.text.NumberFormat;
import java.util.*;

public class RevenueController implements Initializable {

    @FXML private Label walletBalance, soldCount, totalRevenue, averagePrice, maxPrice;
    @FXML private TextField depositAmount;
    @FXML private Button btnDeposit;

    @FXML private TextField revenueSearchField;

    @FXML private TableView<Map<String, Object>> soldTable;
    @FXML private TableColumn<Map<String, Object>, String> colAuctionId, colProductName,
            colWinnerName, colFinalPrice, colEndTime;

    @FXML private TableView<Map<String, Object>> historyTable;
    @FXML private TableColumn<Map<String, Object>, String> colHistType, colHistAmount,
            colHistDesc, colHistTime;

    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));
    private List<Map<String, Object>> allSoldItems = new ArrayList<>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupSoldTable();
        setupHistoryTable();
        loadData();

        if (revenueSearchField != null) {
            revenueSearchField.textProperty().addListener((obs, oldVal, newVal) -> filterTable(newVal));
        }
    }

    private void setupSoldTable() {
        colAuctionId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("auctionId"))));
        colProductName.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("productName", ""))));
        colWinnerName.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("winnerName", "—"))));
        colFinalPrice.setCellValueFactory(d -> {
            Object v = d.getValue().get("finalPrice");
            double price = v instanceof Number ? ((Number) v).doubleValue() : 0;
            return new SimpleStringProperty(fmt.format((long) price) + "đ");
        });
        colEndTime.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("endTime", ""))));
    }

    private void setupHistoryTable() {
        colHistType.setCellValueFactory(d -> {
            String type = String.valueOf(d.getValue().getOrDefault("type", ""));
            String display = switch (type) {
                case "DEPOSIT" -> "➕ Nạp tiền";
                case "BID_DEDUCT" -> "🔨 Trả giá";
                case "REFUND" -> "↩ Hoàn tiền";
                default -> type;
            };
            return new SimpleStringProperty(display);
        });
        colHistAmount.setCellValueFactory(d -> {
            Object v = d.getValue().get("amount");
            double amount = v instanceof Number ? ((Number) v).doubleValue() : 0;
            return new SimpleStringProperty(fmt.format((long) amount) + "đ");
        });
        colHistDesc.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("description", ""))));
        colHistTime.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("createdAt", ""))));
    }

    private void loadData() {
        if (SessionService.getCurrentUser() == null) return;
        int userId = SessionService.getCurrentUser().getId();

        new Thread(() -> {
            try {
                double balance = WalletService.getBalance(userId);
                Map<String, Object> revenue = WalletService.getSellerRevenue(userId);
                List<Map<String, Object>> soldItems = (List<Map<String, Object>>) revenue.getOrDefault("soldItems", List.of());
                allSoldItems = soldItems;
                
                Object totalRev = revenue.getOrDefault("totalRevenue", 0);
                double totalRevVal = totalRev instanceof Number ? ((Number) totalRev).doubleValue() : 0;
                Object soldCnt = revenue.getOrDefault("soldCount", 0);
                int soldCntVal = soldCnt instanceof Number ? ((Number) soldCnt).intValue() : 0;
                
                double averagePriceVal = soldCntVal > 0 ? totalRevVal / soldCntVal : 0;
                double maxPriceVal = 0;
                for (Map<String, Object> item : soldItems) {
                    Object v = item.get("finalPrice");
                    double price = v instanceof Number ? ((Number) v).doubleValue() : 0;
                    if (price > maxPriceVal) {
                        maxPriceVal = price;
                    }
                }
                
                final double finalAvgPrice = averagePriceVal;
                final double finalMaxPrice = maxPriceVal;
                
                List<Map<String, Object>> history = WalletService.getHistory(userId);

                Platform.runLater(() -> {
                    walletBalance.setText(fmt.format((long) balance) + "đ");
                    soldCount.setText(String.valueOf(soldCntVal));
                    totalRevenue.setText(fmt.format((long) totalRevVal) + "đ");
                    averagePrice.setText(fmt.format((long) finalAvgPrice) + "đ");
                    maxPrice.setText(fmt.format((long) finalMaxPrice) + "đ");
                    soldTable.setItems(FXCollections.observableArrayList(soldItems));
                    historyTable.setItems(FXCollections.observableArrayList(history));
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void filterTable(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            soldTable.setItems(FXCollections.observableArrayList(allSoldItems));
            return;
        }

        String lower = keyword.toLowerCase();
        List<Map<String, Object>> filtered = allSoldItems.stream()
                .filter(item -> {
                    String pName = String.valueOf(item.getOrDefault("productName", ""));
                    return pName.toLowerCase().contains(lower);
                })
                .toList();

        soldTable.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML
    private void handleDeposit() {
        if (SessionService.getCurrentUser() == null) return;
        int userId = SessionService.getCurrentUser().getId();

        String amountText = depositAmount.getText().trim().replace(".", "").replace(",", "").replace("đ", "");
        try {
            double amount = Double.parseDouble(amountText);
            if (amount <= 0) {
                showAlert("Lỗi", "Số tiền phải lớn hơn 0");
                return;
            }

            btnDeposit.setDisable(true);
            new Thread(() -> {
                String result = WalletService.deposit(userId, amount);
                Platform.runLater(() -> {
                    btnDeposit.setDisable(false);
                    if ("success".equals(result)) {
                        depositAmount.clear();
                        ClientController.refreshWalletBalance();
                        showAlert("Thành công", "Đã nạp " + fmt.format((long) amount) + "đ vào ví!");
                        loadData();
                    } else {
                        showAlert("Lỗi", result);
                    }
                });
            }).start();
        } catch (NumberFormatException e) {
            showAlert("Lỗi", "Số tiền không hợp lệ");
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
