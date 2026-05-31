package com.build.ecom.Controllers.Client.Components;

import com.build.ecom.Models.Bidder.Bid;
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
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import java.io.File;

import java.net.URL;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

public class ProductDetailController implements Initializable {

    @FXML private Label productNameLabel;
    @FXML private Label statusBadge;
    @FXML private Label priceLabel;
    @FXML private Label bidCountLabel;
    @FXML private Label loadingLabel;
    @FXML private VBox chartContainer;
    @FXML private ImageView productImageView;
    @FXML private Label emojiLabel;
    
    @FXML private LineChart<String, Number> bidHistoryChart;
    @FXML private CategoryAxis xAxis;
    @FXML private NumberAxis yAxis;

    // ── Bid History Table ──
    @FXML private TableView<Bid> bidHistoryTable;
    @FXML private TableColumn<Bid, Integer> colIndex;
    @FXML private TableColumn<Bid, String> colBidder;
    @FXML private TableColumn<Bid, Double> colAmount;
    @FXML private TableColumn<Bid, LocalDateTime> colTime;
    @FXML private TableColumn<Bid, Boolean> colStatus;

    @FXML private javafx.scene.control.TextField txtAutoMaxBid;
    @FXML private javafx.scene.control.TextField txtAutoIncrement;
    @FXML private javafx.scene.control.Button btnAutoBid;
    @FXML private Label lblAutoBidMessage;

    private Auction auction;
    private XYChart.Series<String, Number> bidSeries;
    private Consumer<Response> broadcastListener;
    private int currentBidCount;
    private Runnable onBackCallback;

    /** Gán callback khi người dùng nhấn nút quay lại */
    public void setOnBack(Runnable callback) {
        this.onBackCallback = callback;
    }

    @FXML
    private void handleBack() {
        if (onBackCallback != null) {
            onBackCallback.run();
        }
    }

    private final NumberFormat VND = NumberFormat.getInstance(new Locale("vi", "VN"));
    private final DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        bidSeries = new XYChart.Series<>();
        bidSeries.setName("Lịch sử giá");
        bidHistoryChart.getData().add(bidSeries);
        bidHistoryChart.setLegendVisible(false);
        bidHistoryChart.setAnimated(true);
        // Style axis
        yAxis.setTickLabelFormatter(new NumberAxis.DefaultFormatter(yAxis) {
            @Override
            public String toString(Number object) {
                return VND.format(object.longValue());
            }
        });

        // Setup bid history table columns
        setupTableColumns();
    }

    private void setupTableColumns() {
        // Column # (row number)
        colIndex.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(String.valueOf(getIndex() + 1));
                }
            }
        });

        // Column: Người đặt
        colBidder.setCellValueFactory(new PropertyValueFactory<>("bidderName"));
        colBidder.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    Bid bid = getTableView().getItems().get(getIndex());
                    if (bid.isWinning()) {
                        setStyle("-fx-font-weight: bold; -fx-text-fill: #2ecc71;");
                    } else {
                        setStyle("-fx-text-fill: #555;");
                    }
                }
            }
        });

        // Column: Số tiền
        colAmount.setCellValueFactory(new PropertyValueFactory<>("amount"));
        colAmount.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(VND.format(item.longValue()) + " ₫");
                    Bid bid = getTableView().getItems().get(getIndex());
                    if (bid.isWinning()) {
                        setStyle("-fx-font-weight: bold; -fx-text-fill: #516631;");
                    } else {
                        setStyle("-fx-text-fill: #555;");
                    }
                }
            }
        });

        // Column: Thời gian
        colTime.setCellValueFactory(new PropertyValueFactory<>("bidTime"));
        colTime.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDateTime item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.format(DateTimeFormatter.ofPattern("HH:mm:ss dd/MM")));
                    setStyle("-fx-text-fill: #666;");
                }
            }
        });

        // Column: Trạng thái
        colStatus.setCellValueFactory(new PropertyValueFactory<>("winning"));
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else if (item) {
                    setText("🏆 Thắng");
                    setStyle("-fx-font-weight: bold; -fx-text-fill: #2ecc71;");
                } else {
                    setText("—");
                    setStyle("-fx-text-fill: #aaa;");
                }
            }
        });
    }

    public void setAuction(Auction a) {
        this.auction = a;
        renderHeader();
        disableBiddingForSeller();
        loadBidHistoryAsync();
        subscribeRealtimeUpdates();
    }

    /**
     * Vô hiệu hóa khả năng đặt giá cho người bán (seller không được bid sản phẩm của mình).
     */
    private void disableBiddingForSeller() {
        if (SessionService.isLoggedIn() && auction.getSellerId() == SessionService.getCurrentUser().getId()) {
            // Disable auto-bid controls
            txtAutoMaxBid.setDisable(true);
            txtAutoIncrement.setDisable(true);
            btnAutoBid.setDisable(true);
            lblAutoBidMessage.setText("⚠️ Người bán không thể đặt giá cho sản phẩm của mình");
            lblAutoBidMessage.setStyle("-fx-text-fill:#e67e22; -fx-font-weight:bold;");
        }
    }

    private void renderHeader() {
        productNameLabel.setText(auction.getProductName());
        priceLabel.setText(VND.format((long) auction.getCurrentPrice()) + " đ");
        currentBidCount = auction.getBidCount();
        bidCountLabel.setText(currentBidCount + " lượt đặt");
        
        emojiLabel.setText(auction.getCategoryEmoji());
        loadProductImage(auction.getImagePath());
        
        String status = auction.getStatus() != null ? auction.getStatus().toUpperCase() : "";
        if ("ACTIVE".equals(status)) {
            statusBadge.setText("● ĐANG DIỄN RA");
            statusBadge.setStyle("-fx-background-color: #5A9216;");
        } else if ("SOLD".equals(status)) {
            statusBadge.setText("✔ ĐÃ BÁN");
            statusBadge.setStyle("-fx-background-color: #3665F3;");
        } else {
            statusBadge.setText("■ KẾT THÚC");
            statusBadge.setStyle("-fx-background-color: #888888;");
        }
    }

    private void loadBidHistoryAsync() {
        loadingLabel.setVisible(true);
        loadingLabel.setManaged(true);
        bidHistoryChart.setVisible(false);

        Thread loader = new Thread(() -> {
            try {
                // Returns bids ordered by amount DESC (highest/newest first)
                List<Bid> bids = ServiceProvider.getBidService().getBidsForAuction(auction.getId());
                // Reverse to chronological order (lowest/oldest first)
                Collections.reverse(bids);

                Platform.runLater(() -> {
                    populateChart(bids);
                    populateBidTable(bids);
                    loadingLabel.setVisible(false);
                    loadingLabel.setManaged(false);
                    bidHistoryChart.setVisible(true);
                });
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> {
                    loadingLabel.setText("❌ Không thể tải lịch sử giá: " + e.getMessage());
                });
            }
        });
        loader.setDaemon(true);
        loader.start();
    }

    private void populateBidTable(List<Bid> bids) {
        bidHistoryTable.getItems().clear();
        // Hiển thị từ mới nhất đến cũ nhất (đảo ngược lại)
        List<Bid> reversed = new java.util.ArrayList<>(bids);
        Collections.reverse(reversed);
        bidHistoryTable.getItems().addAll(reversed);
        // Cuộn đến dòng mới nhất
        if (!reversed.isEmpty()) {
            bidHistoryTable.scrollTo(0);
        }
    }

    private void populateChart(List<Bid> bids) {
        bidSeries.getData().clear();

        // 1. Initial point (Starting price)
        String startLabel = auction.getStartTime() != null ? auction.getStartTime().format(timeFmt) : "Bắt đầu";
        XYChart.Data<String, Number> startData = new XYChart.Data<>(startLabel, auction.getStartingPrice());
        bidSeries.getData().add(startData);
        installTooltip(startData, "Giá khởi điểm", auction.getStartingPrice());

        // 2. Add all historical bids
        for (Bid bid : bids) {
            addBidNode(bid.getBidderName(), bid.getAmount(), bid.getBidTime());
        }
    }

    private void addBidNode(String bidderName, double amount, LocalDateTime time) {
        String timeLabel = time != null ? time.format(timeFmt) : LocalDateTime.now().format(timeFmt);
        
        // Ensure unique X-axis label if bids happen in the same second
        String xVal = timeLabel;
        for (XYChart.Data<String, Number> d : bidSeries.getData()) {
            if (d.getXValue().equals(xVal)) {
                xVal = timeLabel + " (" + bidderName + ")";
            }
        }
        
        XYChart.Data<String, Number> data = new XYChart.Data<>(xVal, amount);
        bidSeries.getData().add(data);
        
        String tooltipText = "Người đặt: " + (bidderName != null ? bidderName : "Ẩn danh") 
                           + "\nGiá: " + VND.format((long) amount) + " đ";
        installTooltip(data, tooltipText, amount);
    }

    private void installTooltip(XYChart.Data<String, Number> data, String text, double amount) {
        // Nodes are created after being added to the chart
        data.nodeProperty().addListener((obs, oldNode, newNode) -> {
            if (newNode != null) {
                Tooltip tooltip = new Tooltip(text);
                tooltip.setShowDelay(Duration.millis(100));
                tooltip.setStyle("-fx-font-size: 12px; -fx-background-color: rgba(0,0,0,0.8);");
                Tooltip.install(newNode, tooltip);
                
                // Style node based on status
                if (amount >= auction.getBuyNowPrice() && auction.getBuyNowPrice() > 0) {
                    newNode.setStyle("-fx-background-color: #E07C3A, white;");
                } else {
                    newNode.setStyle("-fx-background-color: #5A9216, white;");
                }
            }
        });
    }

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
                String bidderName = (String) bidData.get("bidderName");
                String bidTimeStr = (String) bidData.get("bidTime");
                LocalDateTime bidTime = bidTimeStr != null ? LocalDateTime.parse(bidTimeStr.replace(" ", "T")) : LocalDateTime.now();

                Platform.runLater(() -> {
                    priceLabel.setText(VND.format((long) amount) + " đ");
                    currentBidCount++;
                    bidCountLabel.setText(currentBidCount + " lượt đặt");
                    addBidNode(bidderName, amount, bidTime);

                    // Cập nhật bảng lịch sử: đánh bại tất cả bid cũ, thêm bid mới vào đầu
                    bidHistoryTable.getItems().forEach(b -> b.setWinning(false));
                    Bid newBid = new Bid();
                    newBid.setAuctionId(auctionId);
                    newBid.setBidderName(bidderName);
                    newBid.setAmount(amount);
                    newBid.setBidTime(bidTime);
                    newBid.setWinning(true);
                    bidHistoryTable.getItems().add(0, newBid);
                    // Refresh table để cập nhật style
                    bidHistoryTable.refresh();
                });
            }
        };

        SocketClient.getInstance().addBroadcastListener(broadcastListener);
    }

    @FXML
    private void onRegisterAutoBid() {
        if (!SessionService.isLoggedIn()) {
            lblAutoBidMessage.setText("❌ Bạn chưa đăng nhập");
            lblAutoBidMessage.setStyle("-fx-text-fill:#e74c3c;");
            return;
        }

        String maxBidText = txtAutoMaxBid.getText().trim();
        String incrementText = txtAutoIncrement.getText().trim();

        if (maxBidText.isEmpty()) {
            lblAutoBidMessage.setText("❌ Vui lòng nhập giá tối đa");
            lblAutoBidMessage.setStyle("-fx-text-fill:#e74c3c;");
            return;
        }

        double maxBid;
        try {
            maxBid = Double.parseDouble(maxBidText.replaceAll("[^\\d.]", ""));
        } catch (NumberFormatException e) {
            lblAutoBidMessage.setText("❌ Giá tối đa không hợp lệ");
            lblAutoBidMessage.setStyle("-fx-text-fill:#e74c3c;");
            return;
        }

        double increment;
        try {
            increment = incrementText.isEmpty() ? 1000
                    : Double.parseDouble(incrementText.replaceAll("[^\\d.]", ""));
        } catch (NumberFormatException e) {
            lblAutoBidMessage.setText("❌ Bước nhảy không hợp lệ");
            lblAutoBidMessage.setStyle("-fx-text-fill:#e74c3c;");
            return;
        }

        if (maxBid <= auction.getCurrentPrice()) {
            lblAutoBidMessage.setText("❌ Giá tối đa phải cao hơn " + VND.format((long) auction.getCurrentPrice()) + "đ");
            lblAutoBidMessage.setStyle("-fx-text-fill:#e74c3c;");
            return;
        }

        btnAutoBid.setDisable(true);
        lblAutoBidMessage.setText("⏳ Đang đăng ký...");
        lblAutoBidMessage.setStyle("-fx-text-fill:#f39c12;");

        Thread registerThread = new Thread(() -> {
            try {
                boolean success = ServiceProvider.getBidService().registerAutoBid(
                        auction.getId(),
                        SessionService.getCurrentUser().getId(),
                        maxBid,
                        increment
                );
                Platform.runLater(() -> {
                    if (success) {
                        lblAutoBidMessage.setText("✅ Đã kích hoạt! Tối đa: " + VND.format((long) maxBid) + "đ");
                        lblAutoBidMessage.setStyle("-fx-text-fill:#2ecc71; -fx-font-weight:bold;");
                        txtAutoMaxBid.clear();
                        txtAutoIncrement.clear();
                    } else {
                        lblAutoBidMessage.setText("❌ Đăng ký thất bại");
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
        }, "AutoBid-Registrar");
        registerThread.setDaemon(true);
        registerThread.start();
    }

    /** Called when the popup is closed to avoid memory leaks */
    public void cleanup() {
        if (ServiceProvider.isSocketMode() && broadcastListener != null) {
            SocketClient.getInstance().removeBroadcastListener(broadcastListener);
            Map<String, Object> reqData = new HashMap<>();
            reqData.put("auctionId", auction.getId());
            SocketClient.getInstance().sendRequestAsync(new Request(ServerConstants.ACTION_LEAVE_AUCTION, reqData));
        }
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
        if (productImageView != null) {
            productImageView.setVisible(false);
            productImageView.setManaged(false);
        }
        if (emojiLabel != null) {
            emojiLabel.setVisible(true);
            emojiLabel.setManaged(true);
            // Có thể đặt emoji theo danh mục nếu muốn, ví dụ: emojiLabel.setText(auction.getCategoryEmoji());
        }
    }
}
