package com.build.ecom.Controllers.Client.Components;

import com.build.ecom.Models.Seller.Auction;
import com.build.ecom.Services.ServiceProvider;
import com.build.ecom.Services.SessionService;
import com.build.ecom.client.network.SocketClient;
import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputDialog;
import javafx.scene.input.MouseEvent;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.fxml.FXMLLoader;
import javafx.util.Duration;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import java.io.File;

import java.net.URL;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Optional;
import java.util.ResourceBundle;

public class ProductCard implements Initializable {

    // ── FXML nodes ──────────────────────────────────────────────────────────
    @FXML private Label emojiLabel;
    @FXML private ImageView productImageView;
    @FXML private Label statusBadge;
    @FXML private Label productNameLabel;
    @FXML private Label categoryLabel;
    @FXML private Label conditionLabel;
    @FXML private Label sellerLabel;
    @FXML private Label priceLabel;
    @FXML private Label bidCountLabel;
    @FXML private Label timerLabel;
    @FXML private Label buyNowLabel;
    @FXML private Button bidBtn;
    @FXML private Button buyNowBtn;

    // ── State ────────────────────────────────────────────────────────────────
    private Auction auction;
    private Timeline countdown;
    private static final NumberFormat VND =
            NumberFormat.getInstance(new Locale("vi", "VN"));

    /** Kept as a field so we can unsubscribe when the card is destroyed. */
    private Consumer<Response> broadcastListener;

    /** Callback khi auction đã bán (để BrowseProduct loại bỏ card) */
    private Runnable onAuctionSold;

    // ── Lifecycle ────────────────────────────────────────────────────────────

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // dữ liệu được inject qua setAuction() sau khi load FXML
    }

    /**
     * Được gọi bởi BrowseProduct sau khi FXMLLoader.load().
     * Truyền Auction vào để card tự render.
     */
    public void setAuction(Auction a) {
        this.auction = a;
        render();
        startCountdown();
        subscribeRealtimeUpdates();
    }

    /**
     * Subscribe to broadcasts so this card's price label updates
     * the moment any client places a bid on this auction.
     */
    private void subscribeRealtimeUpdates() {
        if (!ServiceProvider.isSocketMode()) return;

        // Register as a viewer for this auction to receive broadcasts
        Map<String, Object> reqData = new HashMap<>();
        reqData.put("auctionId", auction.getId());
        SocketClient.getInstance().sendRequestAsync(new Request(ServerConstants.ACTION_VIEW_AUCTION, reqData));

        if (broadcastListener != null) {
            SocketClient.getInstance().removeBroadcastListener(broadcastListener);
        }

        broadcastListener = response -> {
            if (ServerConstants.BROADCAST_BID_UPDATE.equals(response.getAction())) {
                Map<String, Object> bidData = (Map<String, Object>) response.getData();
                if (bidData == null) return;
                int auctionId = ((Number) bidData.get("auctionId")).intValue();
                if (auctionId != auction.getId()) return;

                double amount = ((Number) bidData.get("amount")).doubleValue();
                
                Platform.runLater(() -> {
                    // Update model and labels on FX thread
                    auction.setCurrentPrice(amount);
                    auction.setBidCount(auction.getBidCount() + 1);
                    priceLabel.setText(formatVnd(amount));
                    bidCountLabel.setText(auction.getBidCount() + " bid");

                    // Xử lý gia hạn Anti-sniping
                    if (bidData.containsKey("extended") && (Boolean) bidData.get("extended")) {
                        String newEndTimeStr = (String) bidData.get("newEndTime");
                        if (newEndTimeStr != null) {
                            LocalDateTime newEndTime = LocalDateTime.parse(newEndTimeStr.replace(" ", "T"));
                            auction.setEndTime(newEndTime);
                        }
                    }
                });
            } else if (ServerConstants.BROADCAST_AUCTION_END.equals(response.getAction())) {
                // Auction kết thúc (SOLD hoặc ENDED)
                Map<String, Object> endData = (Map<String, Object>) response.getData();
                if (endData == null) return;
                int endedAuctionId = ((Number) endData.get("auctionId")).intValue();
                if (endedAuctionId != auction.getId()) return;

                Platform.runLater(() -> {
                    hideCard();
                    if (onAuctionSold != null) onAuctionSold.run();
                });
            }
        };

        SocketClient.getInstance().addBroadcastListener(broadcastListener);
    }

    // ── Render ───────────────────────────────────────────────────────────────

    private void render() {
        // Emoji + status
        emojiLabel.setText(auction.getCategoryEmoji());
        loadProductImage(auction.getImagePath());
        applyStatusBadge(auction.getStatus());

        // Tên sản phẩm
        productNameLabel.setText(auction.getProductName());

        // Danh mục
        categoryLabel.setText(auction.getCategory() != null ? auction.getCategory() : "—");

        // Tình trạng (condition lấy từ product – auction ko có, dùng placeholder)
        conditionLabel.setText("Đang đấu giá");

        // Người bán
        sellerLabel.setText("👤 " + (auction.getSellerName() != null ? auction.getSellerName() : "—"));

        // Giá hiện tại
        priceLabel.setText(formatVnd(auction.getCurrentPrice()));

        // Số lượt bid
        bidCountLabel.setText(auction.getBidCount() + " bid");

        // Giá mua ngay
        if (auction.getBuyNowPrice() > 0) {
            buyNowLabel.setText("⚡ Mua ngay: " + formatVnd(auction.getBuyNowPrice()));
            buyNowBtn.setVisible(true);
            buyNowBtn.setManaged(true);
        } else {
            buyNowLabel.setText("");
            buyNowBtn.setVisible(false);
            buyNowBtn.setManaged(false);
        }

        // Disable nếu không còn ACTIVE
        boolean active = auction.isActive();
        bidBtn.setDisable(!active);
        buyNowBtn.setDisable(!active);
    }

    private void applyStatusBadge(String status) {
        if (status == null) status = "";
        switch (status.toUpperCase()) {
            case "ACTIVE" -> {
                statusBadge.setText("● ACTIVE");
                statusBadge.setStyle(
                        "-fx-font-size:10px;-fx-font-weight:bold;-fx-text-fill:#FFFFFF;" +
                                "-fx-background-color:#5A9216;-fx-background-radius:10;-fx-padding:2 8 2 8;");
            }
            case "ENDED" -> {
                statusBadge.setText("■ KẾT THÚC");
                statusBadge.setStyle(
                        "-fx-font-size:10px;-fx-font-weight:bold;-fx-text-fill:#FFFFFF;" +
                                "-fx-background-color:#888888;-fx-background-radius:10;-fx-padding:2 8 2 8;");
            }
            case "SOLD" -> {
                statusBadge.setText("✔ ĐÃ BÁN");
                statusBadge.setStyle(
                        "-fx-font-size:10px;-fx-font-weight:bold;-fx-text-fill:#FFFFFF;" +
                                "-fx-background-color:#3665F3;-fx-background-radius:10;-fx-padding:2 8 2 8;");
            }
            default -> {
                statusBadge.setText(status);
                statusBadge.setStyle(
                        "-fx-font-size:10px;-fx-font-weight:bold;-fx-text-fill:#FFFFFF;" +
                                "-fx-background-color:#AAAAAA;-fx-background-radius:10;-fx-padding:2 8 2 8;");
            }
        }
    }

    // ── Countdown timer ──────────────────────────────────────────────────────

    private void startCountdown() {
        if (auction.getEndTime() == null) {
            timerLabel.setText("—");
            return;
        }
        countdown = new Timeline(new KeyFrame(Duration.seconds(1), e -> tickCountdown()));
        countdown.setCycleCount(Timeline.INDEFINITE);
        countdown.play();
        tickCountdown(); // render ngay lần đầu
    }

    private void tickCountdown() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime end = auction.getEndTime();
        if (end == null || now.isAfter(end)) {
            timerLabel.setText("Đã kết thúc");
            timerLabel.setStyle("-fx-font-size:12px;-fx-text-fill:#888888;");
            if (countdown != null) countdown.stop();
            bidBtn.setDisable(true);
            buyNowBtn.setDisable(true);
            return;
        }
        long secs = ChronoUnit.SECONDS.between(now, end);
        long h = secs / 3600;
        long m = (secs % 3600) / 60;
        long s = secs % 60;

        String text;
        if (h > 24) {
            text = (h / 24) + " ngày " + (h % 24) + " giờ";
        } else {
            text = String.format("%02d:%02d:%02d", h, m, s);
        }

        // Đổi màu khi < 1 giờ
        if (h == 0) {
            timerLabel.setStyle("-fx-font-size:12px;-fx-text-fill:#CC3300;-fx-font-weight:bold;");
        } else {
            timerLabel.setStyle("-fx-font-size:12px;-fx-text-fill:#E07C3A;");
        }
        timerLabel.setText("⏰ " + text);
    }

    /** Set callback khi auction đã bán */
    public void setOnAuctionSold(Runnable callback) {
        this.onAuctionSold = callback;
    }

    /** Ẩn card (khi auction đã bán/kết thúc) */
    public void hideCard() {
        stopCountdown();
        if (productNameLabel != null && productNameLabel.getParent() != null) {
            Node cardNode = productNameLabel.getParent();
            while (cardNode.getParent() != null && !(cardNode.getParent() instanceof FlowPane)) {
                cardNode = cardNode.getParent();
            }
            if (cardNode.getParent() instanceof FlowPane flowPane) {
                flowPane.getChildren().remove(cardNode);
            } else {
                cardNode.setVisible(false);
                cardNode.setManaged(false);
            }
        }
    }

    /** Dọn timeline và realtime listeners khi card bị gỡ khỏi scene graph */
    public void stopCountdown() {
        if (countdown != null) countdown.stop();
        if (ServiceProvider.isSocketMode() && broadcastListener != null) {
            SocketClient.getInstance().removeBroadcastListener(broadcastListener);
            Map<String, Object> reqData = new HashMap<>();
            reqData.put("auctionId", auction.getId());
            SocketClient.getInstance().sendRequestAsync(new Request(ServerConstants.ACTION_LEAVE_AUCTION, reqData));
        }
    }

    // ── Actions ──────────────────────────────────────────────────────────────

    @FXML
    private void handleBid() {
        if (!SessionService.isLoggedIn()) {
            showAlert(Alert.AlertType.WARNING, "Chưa đăng nhập", "Vui lòng đăng nhập để đặt giá.");
            return;
        }

        double minNext = auction.getCurrentPrice() + Math.max(auction.getMinBidIncrement(), 1);
        TextInputDialog dialog = new TextInputDialog(String.valueOf((long) minNext));
        dialog.setTitle("Đặt giá — " + auction.getProductName());
        dialog.setHeaderText("Giá hiện tại: " + formatVnd(auction.getCurrentPrice())
                + "\nBước giá tối thiểu: " + formatVnd(auction.getMinBidIncrement()));
        dialog.setContentText("Nhập giá của bạn (₫):");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(raw -> {
            try {
                double amount = Double.parseDouble(raw.replaceAll("[^\\d.]", ""));
                if (amount < minNext) {
                    showAlert(Alert.AlertType.WARNING, "Giá không hợp lệ",
                            "Giá đặt phải ít nhất " + formatVnd(minNext));
                    return;
                }

                // Place bid synchronously in a background thread to prevent UI freezing
                Thread bidThread = new Thread(() -> {
                    try {
                        boolean ok = ServiceProvider.getBidService().placeBid(
                                auction.getId(),
                                SessionService.getCurrentUser().getId(),
                                amount
                        );
                        Platform.runLater(() -> {
                            if (ok) {
                                showAlert(Alert.AlertType.INFORMATION, "Đặt giá thành công!",
                                        "Bạn đã đặt " + formatVnd(amount)
                                                + " cho \u201c" + auction.getProductName() + "\u201d.");
                                // For Local mode, immediately update card UI
                                if (!ServiceProvider.isSocketMode()) {
                                    auction.setCurrentPrice(amount);
                                    auction.setBidCount(auction.getBidCount() + 1);
                                    priceLabel.setText(formatVnd(amount));
                                    bidCountLabel.setText(auction.getBidCount() + " bid");
                                }
                            } else {
                                showAlert(Alert.AlertType.WARNING, "Đặt giá thất bại",
                                        "Phiên đấu giá đã kết thúc hoặc giá của bạn quá thấp.");
                            }
                        });
                    } catch (Exception ex) {
                        Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Lỗi đặt giá", ex.getMessage()));
                    }
                }, "Bid-Worker");
                bidThread.setDaemon(true);
                bidThread.start();

            } catch (NumberFormatException ex) {
                showAlert(Alert.AlertType.ERROR, "Lỗi", "Vui lòng nhập số hợp lệ.");
            } catch (Exception ex) {
                showAlert(Alert.AlertType.ERROR, "Lỗi đặt giá", ex.getMessage());
            }
        });
    }

    @FXML
    private void handleBuyNow() {
        if (!SessionService.isLoggedIn()) {
            showAlert(Alert.AlertType.WARNING, "Chưa đăng nhập", "Vui lòng đăng nhập để mua ngay.");
            return;
        }
        double price = auction.getBuyNowPrice();
        javafx.scene.control.Alert confirm = new javafx.scene.control.Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Mua ngay");
        confirm.setHeaderText("Mua "  + auction.getProductName() + "?");
        confirm.setContentText("Bạn sẽ mua ngay với giá: " + formatVnd(price));
        Optional<javafx.scene.control.ButtonType> opt = confirm.showAndWait();
        if (opt.isPresent() && opt.get() == javafx.scene.control.ButtonType.OK) {
            Thread buyNowThread = new Thread(() -> {
                try {
                    boolean ok = ServiceProvider.getBidService().placeBid(auction.getId(),
                            SessionService.getCurrentUser().getId(), price);
                    Platform.runLater(() -> {
                        if (!ok) {
                            showAlert(Alert.AlertType.WARNING, "Mua thất bại",
                                    "Phiên đấu giá đã kết thúc hoặc không thể thực hiện giao dịch.");
                            return;
                        }
                        showAlert(Alert.AlertType.INFORMATION, "Mua thành công!",
                                "Chúc mừng! Bạn đã mua \u201c" + auction.getProductName() + "\u201d với giá " + formatVnd(price) + ".");
                        // Ẩn card khỏi danh sách đấu giá
                        hideCard();
                        if (onAuctionSold != null) onAuctionSold.run();
                    });
                } catch (Exception ex) {
                    Platform.runLater(() -> showAlert(Alert.AlertType.ERROR, "Lỗi mua ngay", ex.getMessage()));
                }
            }, "BuyNow-Worker");
            buyNowThread.setDaemon(true);
            buyNowThread.start();
        }
    }

    @FXML
    private void handleViewDetail(MouseEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/Fxml/Client/ProductDetail.fxml"));
            Parent detailView = loader.load();

            ProductDetailController controller = loader.getController();
            controller.setAuction(this.auction);

            // Tìm StackPane bidderContent từ scene graph để chuyển trang
            Node source = (Node) event.getSource();
            StackPane bidderContent = findBidderContent(source);
            if (bidderContent != null) {
                // Lưu nội dung hiện tại để quay lại
                ObservableList<Node> previousContent = FXCollections.observableArrayList(bidderContent.getChildren());

                // Load trang chi tiết vào bidderContent
                bidderContent.getChildren().setAll(detailView);

                // Gán callback quay lại
                controller.setOnBack(() -> {
                    controller.cleanup();
                    bidderContent.getChildren().setAll(previousContent);
                });
            } else {
                // Fallback: mở popup nếu không tìm thấy bidderContent
                Stage stage = new Stage();
                stage.initModality(Modality.APPLICATION_MODAL);
                stage.setTitle("Chi tiết phiên đấu giá - " + auction.getProductName());
                stage.setScene(new Scene(detailView));
                stage.setOnHidden(e -> controller.cleanup());
                stage.showAndWait();
            }
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Lỗi tải trang", "Không thể mở chi tiết sản phẩm: " + e.getMessage());
        }
    }

    /**
     * Tìm StackPane bidderContent trong cây scene (đi lên từ node hiện tại).
     */
    private StackPane findBidderContent(Node node) {
        javafx.scene.Parent parent = node.getParent();
        while (parent != null) {
            if (parent instanceof StackPane stackPane && "bidderContent".equals(stackPane.getId())) {
                return stackPane;
            }
            parent = parent.getParent();
        }
        return null;
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private String formatVnd(double amount) {
        return VND.format((long) amount) + " ₫";
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(content);
        a.showAndWait();
    }

    private void loadProductImage(String imagePath) {
        if (imagePath == null || imagePath.isBlank() || imagePath.length() <= 2) {
            showEmojiFallback();
            return;
        }

        try {
            Image image = null;
            if (imagePath.startsWith("http://") || imagePath.startsWith("https://")) {
                image = new Image(imagePath, true);
            } else {
                URL resourceUrl = getClass().getResource(imagePath);
                if (resourceUrl != null) {
                    image = new Image(resourceUrl.toExternalForm(), true);
                } else {
                    File file = new File(imagePath);
                    if (file.exists() && file.isFile()) {
                        image = new Image(file.toURI().toString(), true);
                    }
                }
            }

            if (image != null) {
                final Image finalImg = image;
                if (finalImg.isBackgroundLoading()) {
                    finalImg.progressProperty().addListener((obs, oldVal, newVal) -> {
                        if (newVal.doubleValue() == 1.0 && !finalImg.isError()) {
                            Platform.runLater(() -> {
                                productImageView.setImage(finalImg);
                                productImageView.setVisible(true);
                                productImageView.setManaged(true);
                                emojiLabel.setVisible(false);
                                emojiLabel.setManaged(false);
                            });
                        }
                    });
                } else if (!finalImg.isError()) {
                    productImageView.setImage(finalImg);
                    productImageView.setVisible(true);
                    productImageView.setManaged(true);
                    emojiLabel.setVisible(false);
                    emojiLabel.setManaged(false);
                } else {
                    showEmojiFallback();
                }
            } else {
                showEmojiFallback();
            }
        } catch (Exception e) {
            showEmojiFallback();
        }
    }

    private void showEmojiFallback() {
        productImageView.setVisible(false);
        productImageView.setManaged(false);
        emojiLabel.setVisible(true);
        emojiLabel.setManaged(true);
    }
}
