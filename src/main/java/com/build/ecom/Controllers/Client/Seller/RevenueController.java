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
                case "SALE_INCOME" -> "💰 Thu nhập bán hàng";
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
        if (SessionService.getCurrentUser() == null) {
            Platform.runLater(() -> showAlert("Lỗi", "Vui lòng đăng nhập lại"));
            return;
        }
        int userId = SessionService.getCurrentUser().getId();

        new Thread(() -> {
            try {
                double balance = WalletService.getBalance(userId);
                
                Map<String, Object> revenue = WalletService.getSellerRevenue(userId);
                if (revenue == null) {
                    revenue = new HashMap<>();
                    revenue.put("soldItems", new ArrayList<>());
                    revenue.put("totalRevenue", 0);
                    revenue.put("soldCount", 0);
                }
                
                List<Map<String, Object>> soldItems = new ArrayList<>();
                Object soldItemsObj = revenue.get("soldItems");
                if (soldItemsObj instanceof List<?> rawList) {
                    for (Object item : rawList) {
                        if (item instanceof Map<?, ?>) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> mapItem = new HashMap<>((Map<String, Object>) item);
                            soldItems.add(mapItem);
                        }
                    }
                }
                
                allSoldItems = soldItems;
                
                double totalRevVal = 0;
                int soldCntVal = 0;
                try {
                    Object totalRev = revenue.get("totalRevenue");
                    if (totalRev instanceof Number n) totalRevVal = n.doubleValue();
                } catch (Exception ignored) {}
                try {
                    Object soldCnt = revenue.get("soldCount");
                    if (soldCnt instanceof Number n) soldCntVal = n.intValue();
                } catch (Exception ignored) {}
                
                double averagePriceVal = soldCntVal > 0 ? totalRevVal / soldCntVal : 0;
                double maxPriceVal = 0;
                for (Map<String, Object> item : soldItems) {
                    try {
                        Object v = item.get("finalPrice");
                        double price = v instanceof Number ? ((Number) v).doubleValue() : 0;
                        if (price > maxPriceVal) maxPriceVal = price;
                    } catch (Exception ignored) {}
                }
                
                final double finalBalance = balance;
                final double finalTotalRev = totalRevVal;
                final int finalSoldCnt = soldCntVal;
                final double finalAvgPrice = averagePriceVal;
                final double finalMaxPrice = maxPriceVal;
                
                List<Map<String, Object>> history = WalletService.getHistory(userId);

                Platform.runLater(() -> {
                    walletBalance.setText(fmt.format((long) finalBalance) + "đ");
                    soldCount.setText(String.valueOf(finalSoldCnt));
                    totalRevenue.setText(fmt.format((long) finalTotalRev) + "đ");
                    averagePrice.setText(fmt.format((long) finalAvgPrice) + "đ");
                    maxPrice.setText(fmt.format((long) finalMaxPrice) + "đ");
                    soldTable.setItems(FXCollections.observableArrayList(soldItems));
                    historyTable.setItems(FXCollections.observableArrayList(history));
                });
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> {
                    showAlert("Lỗi", "Không thể tải dữ liệu doanh thu: " + e.getMessage());
                });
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
