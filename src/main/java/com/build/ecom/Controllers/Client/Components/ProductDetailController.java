package com.build.ecom.Controllers.Client.Components;

import com.build.ecom.Models.Bidder.Bid;
import com.build.ecom.Models.Seller.Auction;
import com.build.ecom.Services.BidService;
import com.build.ecom.Services.SocketService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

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
    
    @FXML private LineChart<String, Number> bidHistoryChart;
    @FXML private CategoryAxis xAxis;
    @FXML private NumberAxis yAxis;

    private Auction auction;
    private XYChart.Series<String, Number> bidSeries;
    private SocketService.PriceUpdateListener priceListener;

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
    }

    public void setAuction(Auction a) {
        this.auction = a;
        renderHeader();
        loadBidHistoryAsync();
        subscribeRealtimeUpdates();
    }

    private void renderHeader() {
        productNameLabel.setText(auction.getProductName());
        priceLabel.setText(VND.format((long) auction.getCurrentPrice()) + " đ");
        bidCountLabel.setText(auction.getBidCount() + " lượt đặt");
        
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
                List<Bid> bids = BidService.getBidsForAuction(auction.getId());
                // Reverse to chronological order (lowest/oldest first)
                Collections.reverse(bids);

                Platform.runLater(() -> {
                    populateChart(bids);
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
        SocketService ss = SocketService.getInstance();
        if (priceListener != null) ss.removePriceUpdateListener(priceListener);

        priceListener = (auctionId, currentPrice, bidCount) -> {
            if (auctionId != auction.getId()) return;
            
            // UI Thread update
            priceLabel.setText(VND.format((long) currentPrice) + " đ");
            bidCountLabel.setText(bidCount + " lượt đặt");
            
            // Add new node to chart
            // We don't have bidderName here from the socket message (the basic UPDATE_PRICE event only has ID, Price, Count), 
            // but we can show "Bid mới". Alternatively, the SocketMessage from server actually includes bidderId.
            // Let's just say "Bid mới" for real-time
            addBidNode("Bid mới", currentPrice, LocalDateTime.now());
        };
        ss.addPriceUpdateListener(priceListener);
    }

    /** Called when the popup is closed to avoid memory leaks */
    public void cleanup() {
        SocketService.getInstance().removePriceUpdateListener(priceListener);
    }
}
