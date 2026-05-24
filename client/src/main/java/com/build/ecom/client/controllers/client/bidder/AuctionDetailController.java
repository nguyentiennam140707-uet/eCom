package com.build.ecom.client.controllers.client.bidder;

import com.build.ecom.client.ClientApp;
import com.build.ecom.client.network.SocketClient;
import com.build.ecom.client.service.ClientServiceProxy;
import com.build.ecom.client.session.SessionStore;
import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Response;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.text.NumberFormat;
import java.util.*;
import java.util.function.Consumer;

/**
 * Controller cho màn hình chi tiết auction + đặt giá.
 * - Load thông tin auction từ server
 * - Xử lý đặt giá
 * - Nhận broadcast BID_UPDATE realtime
 * - Hiển thị lịch sử bid
 */
public class AuctionDetailController implements Initializable {

    @FXML private Label lblTitle, lblStatus, lblProductName, lblCategory, lblSeller;
    @FXML private Label lblStartPrice, lblMinIncrement, lblEndTime;
    @FXML private Label lblCurrentPrice, lblBidCount, lblBidMessage;
    @FXML private TextField txtBidAmount, txtAutoMaxBid, txtAutoIncrement;
    @FXML private Button btnBack, btnPlaceBid, btnAutoBid;
    @FXML private Label lblAutoBidMessage;
    @FXML private TableView<Map<String, Object>> bidTable;
    @FXML private TableColumn<Map<String, Object>, String> colBidder, colAmount, colTime;

    private final ClientServiceProxy service = ClientApp.getService();
    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));
    private final ObservableList<Map<String, Object>> bidList = FXCollections.observableArrayList();

    private int auctionId = -1;
    private double currentPrice;
    private double minIncrement;

    // Callback cho broadcast từ server
    private Consumer<Response> broadcastHandler;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupTableColumns();
        bidTable.setItems(bidList);
    }

    /**
     * Được gọi bởi BrowseProductsController sau khi load FXML.
     * Truyền auctionId vào để load dữ liệu.
     */
    public void setAuctionId(int auctionId) {
        this.auctionId = auctionId;
        loadAuctionDetail();
        loadBidHistory();
        subscribeBroadcast();
    }

    private void setupTableColumns() {
        colBidder.setCellValueFactory(d ->
                new SimpleStringProperty((String) d.getValue().getOrDefault("bidderName", "—")));
        colAmount.setCellValueFactory(d ->
                new SimpleStringProperty(fmt.format(((Number) d.getValue().get("amount")).longValue()) + "đ"));
        colTime.setCellValueFactory(d ->
                new SimpleStringProperty((String) d.getValue().getOrDefault("bidTime", "—")));
    }

    /**
     * Load thông tin auction từ server.
     */
    private void loadAuctionDetail() {
        new Thread(() -> {
            try {
                Response r = service.getAuctionById(auctionId);
                if (r.isSuccess()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = (Map<String, Object>) r.getData();
                    Platform.runLater(() -> populateAuctionInfo(data));
                } else {
                    Platform.runLater(() -> lblBidMessage.setText("❌ " + r.getMessage()));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * Hiển thị thông tin auction lên UI.
     */
    @SuppressWarnings("unchecked")
    private void populateAuctionInfo(Map<String, Object> data) {
        String productName = (String) data.getOrDefault("productName", "—");
        lblProductName.setText(productName);
        lblTitle.setText("🏷️ " + productName);

        lblCategory.setText((String) data.getOrDefault("category", "—"));
        lblSeller.setText((String) data.getOrDefault("sellerName", "—"));

        currentPrice = ((Number) data.getOrDefault("currentPrice", 0)).doubleValue();
        minIncrement = ((Number) data.getOrDefault("minIncrement", 0)).doubleValue();

        lblStartPrice.setText(fmt.format(((Number) data.getOrDefault("startingPrice", 0)).longValue()) + "đ");
        lblMinIncrement.setText(fmt.format(((Number) data.getOrDefault("minIncrement", 0)).longValue()) + "đ");
        lblEndTime.setText((String) data.getOrDefault("endTime", "—"));

        lblCurrentPrice.setText(fmt.format((long) currentPrice) + "đ");
        lblBidCount.setText(String.valueOf(data.getOrDefault("bidCount", 0)));

        String status = (String) data.getOrDefault("status", "UNKNOWN");
        lblStatus.setText(status);
        if ("ACTIVE".equals(status) || "RUNNING".equals(status)) {
            lblStatus.setStyle("-fx-font-size:14px; -fx-text-fill:#2ecc71; -fx-font-weight:bold;");
            btnPlaceBid.setDisable(false);
            txtBidAmount.setDisable(false);
        } else {
            lblStatus.setStyle("-fx-font-size:14px; -fx-text-fill:#e74c3c; -fx-font-weight:bold;");
            btnPlaceBid.setDisable(true);
            txtBidAmount.setDisable(true);
        }
    }

    /**
     * Load lịch sử bid cho auction.
     */
    private void loadBidHistory() {
        new Thread(() -> {
            try {
                Response r = service.getBidsForAuction(auctionId);
                if (r.isSuccess()) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> bids = (List<Map<String, Object>>) r.getData();
                    Platform.runLater(() -> bidList.setAll(bids));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * Subscribe vào auction viewers để nhận broadcast BID_UPDATE.
     */
    private void subscribeBroadcast() {
        // Gửi VIEW_AUCTION để server biết client đang xem auction này
        new Thread(() -> {
            try {
                service.viewAuction(auctionId);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();

        // Đăng ký callback để nhận broadcast
        broadcastHandler = response -> {
            switch (response.getAction()) {
                case ServerConstants.BROADCAST_BID_UPDATE -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> bidData = (Map<String, Object>) response.getData();

                    // Chỉ xử lý broadcast cho auction hiện tại
                    int broadcastAuctionId = ((Number) bidData.get("auctionId")).intValue();
                    if (broadcastAuctionId != auctionId) return;

                    Platform.runLater(() -> {
                        // Cập nhật giá hiện tại
                        double newAmount = ((Number) bidData.get("amount")).doubleValue();
                        currentPrice = newAmount;
                        lblCurrentPrice.setText(fmt.format((long) newAmount) + "đ");

                        // Cập nhật số bid
                        int count = bidList.size() + 1;
                        lblBidCount.setText(String.valueOf(count));

                        // Thêm bid mới vào đầu danh sách
                        Map<String, Object> newBid = new HashMap<>(bidData);
                        bidList.add(0, newBid);

                        // Cập nhật endTime nếu có anti-sniping extension
                        if (bidData.containsKey("newEndTime")) {
                            lblEndTime.setText((String) bidData.get("newEndTime"));
                        }

                        // Hiệu ứng flash
                        lblBidMessage.setText("🔔 Có bid mới: " + fmt.format((long) newAmount) + "đ");
                        lblBidMessage.setStyle("-fx-text-fill:#3498db; -fx-font-weight:bold;");

                        // Xóa message sau 3 giây
                        clearMessageAfterDelay(3000);
                    });
                }
                case ServerConstants.BROADCAST_ANTI_SNIPING -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> snipingData = (Map<String, Object>) response.getData();

                    int snipingAuctionId = ((Number) snipingData.get("auctionId")).intValue();
                    if (snipingAuctionId != auctionId) return;

                    Platform.runLater(() -> {
                        // Cập nhật endTime mới
                        String newEndTime = (String) snipingData.get("newEndTime");
                        int extensionSec = ((Number) snipingData.get("extensionSeconds")).intValue();
                        lblEndTime.setText(newEndTime);

                        // Hiển thị thông báo anti-sniping
                        String triggeredBy = (String) snipingData.get("triggeredBy");
                        lblBidMessage.setText("⏰ Anti-sniping: Đấu giá được gia hạn thêm " + extensionSec + "s (bởi " + triggeredBy + ")");
                        lblBidMessage.setStyle("-fx-text-fill:#e67e22; -fx-font-weight:bold;");
                        clearMessageAfterDelay(5000);
                    });
                }
                case ServerConstants.BROADCAST_AUCTION_END -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> endData = (Map<String, Object>) response.getData();

                    int endAuctionId = ((Number) endData.get("auctionId")).intValue();
                    if (endAuctionId != auctionId) return;

                    Platform.runLater(() -> {
                        lblStatus.setText((String) endData.getOrDefault("status", "FINISHED"));
                        lblStatus.setStyle("-fx-font-size:14px; -fx-text-fill:#e74c3c; -fx-font-weight:bold;");
                        btnPlaceBid.setDisable(true);
                        txtBidAmount.setDisable(true);

                        String winnerName = (String) endData.getOrDefault("winnerName", "—");
                        lblBidMessage.setText("🏆 Đấu giá kết thúc! Người thắng: " + winnerName);
                        lblBidMessage.setStyle("-fx-text-fill:#9b59b6; -fx-font-weight:bold;");
                    });
                }
            }
        };
        SocketClient.getInstance().setBroadcastCallback(broadcastHandler);
    }

    /**
     * Xử lý nút Đặt giá.
     */
    @FXML
    private void onPlaceBid() {
        String amountText = txtBidAmount.getText().trim();
        if (amountText.isEmpty()) {
            showBidError("Vui lòng nhập số tiền");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText.replace(",", "").replace(".", ""));
        } catch (NumberFormatException e) {
            showBidError("Số tiền không hợp lệ");
            return;
        }

        if (amount <= currentPrice) {
            showBidError("Giá đặt phải cao hơn giá hiện tại (" + fmt.format((long) currentPrice) + "đ)");
            return;
        }

        if (amount < currentPrice + minIncrement) {
            showBidError("Giá đặt phải tối thiểu " + fmt.format((long) (currentPrice + minIncrement)) + "đ");
            return;
        }

        SessionStore session = SessionStore.getInstance();
        if (!session.isLoggedIn()) {
            showBidError("Bạn chưa đăng nhập");
            return;
        }

        btnPlaceBid.setDisable(true);
        lblBidMessage.setText("⏳ Đang đặt giá...");
        lblBidMessage.setStyle("-fx-text-fill:#f39c12;");

        new Thread(() -> {
            try {
                Response r = service.placeBid(auctionId, session.getUserId(), amount, session.getUserName());
                Platform.runLater(() -> {
                    if (r.isSuccess()) {
                        lblBidMessage.setText("✅ Đặt giá thành công!");
                        lblBidMessage.setStyle("-fx-text-fill:#2ecc71; -fx-font-weight:bold;");
                        // Cập nhật currentPrice từ response để bid lần sau đúng
                        try {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> bidData = (Map<String, Object>) r.getData();
                            if (bidData != null && bidData.containsKey("amount")) {
                                double newPrice = ((Number) bidData.get("amount")).doubleValue();
                                currentPrice = newPrice;
                                lblCurrentPrice.setText(fmt.format((long) newPrice) + "đ");
                            }
                        } catch (Exception ignored) {}
                        txtBidAmount.clear();
                    } else {
                        showBidError(r.getMessage());
                    }
                    btnPlaceBid.setDisable(false);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showBidError("Lỗi kết nối: " + e.getMessage());
                    btnPlaceBid.setDisable(false);
                });
            }
        }).start();

        // Safety: re-enable button sau 10s nếu có vấn đề timeout
        new Thread(() -> {
            try { Thread.sleep(10000); } catch (InterruptedException ignored) {}
            Platform.runLater(() -> btnPlaceBid.setDisable(false));
        }).start();
    }

    /**
     * Xóa thông báo sau delay milliseconds.
     */
    private void clearMessageAfterDelay(int delayMs) {
        new Thread(() -> {
            try {
                Thread.sleep(delayMs);
                Platform.runLater(() -> lblBidMessage.setText(""));
            } catch (InterruptedException ignored) {}
        }).start();
    }

    /**
     * Xử lý nút Đăng ký Auto-Bid.
     */
    @FXML
    private void onRegisterAutoBid() {
        String maxBidText = txtAutoMaxBid.getText().trim();
        String incrementText = txtAutoIncrement.getText().trim();

        if (maxBidText.isEmpty()) {
            lblAutoBidMessage.setText("❌ Vui lòng nhập giá tối đa");
            lblAutoBidMessage.setStyle("-fx-text-fill:#e74c3c;");
            return;
        }

        double maxBid;
        try {
            maxBid = Double.parseDouble(maxBidText.replace(",", "").replace(".", ""));
        } catch (NumberFormatException e) {
            lblAutoBidMessage.setText("❌ Giá tối đa không hợp lệ");
            lblAutoBidMessage.setStyle("-fx-text-fill:#e74c3c;");
            return;
        }

        double increment;
        try {
            increment = incrementText.isEmpty() ? 1000
                    : Double.parseDouble(incrementText.replace(",", "").replace(".", ""));
        } catch (NumberFormatException e) {
            lblAutoBidMessage.setText("❌ Bước nhảy không hợp lệ");
            lblAutoBidMessage.setStyle("-fx-text-fill:#e74c3c;");
            return;
        }

        if (maxBid <= currentPrice) {
            lblAutoBidMessage.setText("❌ Giá tối đa phải cao hơn giá hiện tại (" + fmt.format((long) currentPrice) + "đ)");
            lblAutoBidMessage.setStyle("-fx-text-fill:#e74c3c;");
            return;
        }

        SessionStore session = SessionStore.getInstance();
        if (!session.isLoggedIn()) {
            lblAutoBidMessage.setText("❌ Bạn chưa đăng nhập");
            lblAutoBidMessage.setStyle("-fx-text-fill:#e74c3c;");
            return;
        }

        btnAutoBid.setDisable(true);
        lblAutoBidMessage.setText("⏳ Đang đăng ký...");
        lblAutoBidMessage.setStyle("-fx-text-fill:#f39c12;");

        new Thread(() -> {
            try {
                Response r = service.registerAutoBid(auctionId, session.getUserId(), maxBid, increment);
                Platform.runLater(() -> {
                    if (r.isSuccess()) {
                        lblAutoBidMessage.setText("✅ Auto-bid đã đăng ký! Tối đa: " + fmt.format((long) maxBid) + "đ");
                        lblAutoBidMessage.setStyle("-fx-text-fill:#2ecc71; -fx-font-weight:bold;");
                        txtAutoMaxBid.clear();
                        txtAutoIncrement.clear();
                    } else {
                        lblAutoBidMessage.setText("❌ " + r.getMessage());
                        lblAutoBidMessage.setStyle("-fx-text-fill:#e74c3c;");
                    }
                    btnAutoBid.setDisable(false);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    lblAutoBidMessage.setText("❌ Lỗi: " + e.getMessage());
                    lblAutoBidMessage.setStyle("-fx-text-fill:#e74c3c;");
                    btnAutoBid.setDisable(false);
                });
            }
        }).start();
    }

    private void showBidError(String message) {
        lblBidMessage.setText("❌ " + message);
        lblBidMessage.setStyle("-fx-text-fill:#e74c3c; -fx-font-weight:bold;");
    }

    /**
     * Nút Quay lại: hủy subscribe và quay về danh sách.
     */
    @FXML
    private void onBack() {
        // Hủy broadcast callback
        SocketClient.getInstance().setBroadcastCallback(null);

        // Gửi LEAVE_AUCTION
        new Thread(() -> {
            try {
                service.leaveAuction(auctionId);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();

        // Quay về trang browse
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    getClass().getResource("/Fxml/Client/Bidder/BrowseProductsController.fxml"));
            javafx.scene.Node view = loader.load();
            // Lấy bidderContent từ parent và thay thế
            btnBack.getScene().getRoot().lookup("#bidderContent");
            // Thay thế trực tiếp trong StackPane cha
            if (btnBack.getParent() != null && btnBack.getParent().getParent() != null) {
                javafx.scene.layout.StackPane content = (javafx.scene.layout.StackPane)
                        btnBack.getScene().getRoot().lookup("#bidderContent");
                if (content != null) {
                    content.getChildren().setAll(view);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}