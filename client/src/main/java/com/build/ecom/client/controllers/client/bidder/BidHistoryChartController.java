package com.build.ecom.client.controllers.client.bidder;

import com.build.ecom.client.ClientApp;
import com.build.ecom.client.network.SocketClient;
import com.build.ecom.client.service.ClientServiceProxy;
import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Response;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

import java.net.URL;
import java.text.NumberFormat;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;

/**
 * Controller cho Bid History Chart.
 * Hiển thị LineChart giá theo thời gian.
 * Khi nhận BID_UPDATE broadcast → thêm điểm mới vào chart.
 */
public class BidHistoryChartController implements Initializable {

    @FXML private Button btnBack;
    @FXML private Label lblTitle, lblCurrentPrice;
    @FXML private LineChart<String, Number> priceChart;
    @FXML private CategoryAxis timeAxis;
    @FXML private NumberAxis priceAxis;

    private final ClientServiceProxy service = ClientApp.getService();
    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));
    private final DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss");

    private XYChart.Series<String, Number> priceSeries;
    private int auctionId = -1;
    private Consumer<Response> broadcastHandler;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        priceSeries = new XYChart.Series<>();
        priceSeries.setName("Giá đấu giá");
        priceChart.getData().add(priceSeries);
        priceChart.setLegendVisible(true);
        priceChart.setAnimated(false);
    }

    /**
     * Được gọi từ AuctionDetailController để load chart.
     */
    public void setAuctionId(int auctionId) {
        this.auctionId = auctionId;
        lblTitle.setText("📊 Biểu đồ giá - Auction #" + auctionId);
        loadBidHistory();
        subscribeBroadcast();
    }

    /**
     * Load lịch sử bid từ server và vẽ chart.
     */
    private void loadBidHistory() {
        new Thread(() -> {
            try {
                Response r = service.getBidsForAuction(auctionId);
                if (r.isSuccess()) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> bids = (List<Map<String, Object>>) r.getData();

                    // Sắp xếp theo thời gian tăng dần
                    bids.sort((a, b) -> {
                        String ta = (String) a.getOrDefault("bidTime", "");
                        String tb = (String) b.getOrDefault("bidTime", "");
                        return ta.compareTo(tb);
                    });

                    Platform.runLater(() -> {
                        priceSeries.getData().clear();
                        for (Map<String, Object> bid : bids) {
                            double amount = ((Number) bid.get("amount")).doubleValue();
                            String time = (String) bid.getOrDefault("bidTime", "");
                            // Format time ngắn gọn
                            String shortTime = time.length() > 10 ? time.substring(time.length() - 8) : time;
                            priceSeries.getData().add(new XYChart.Data<>(shortTime, amount));
                        }
                        if (!bids.isEmpty()) {
                            double lastPrice = ((Number) bids.get(bids.size() - 1).get("amount")).doubleValue();
                            lblCurrentPrice.setText("Giá hiện tại: " + fmt.format((long) lastPrice) + "đ");
                        }
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * Subscribe broadcast để cập nhật chart realtime.
     */
    private void subscribeBroadcast() {
        broadcastHandler = response -> {
            if (ServerConstants.BROADCAST_BID_UPDATE.equals(response.getAction())) {
                @SuppressWarnings("unchecked")
                Map<String, Object> bidData = (Map<String, Object>) response.getData();

                int broadcastAuctionId = ((Number) bidData.get("auctionId")).intValue();
                if (broadcastAuctionId != auctionId) return;

                double amount = ((Number) bidData.get("amount")).doubleValue();
                String time = LocalTime.now().format(timeFmt);

                Platform.runLater(() -> {
                    priceSeries.getData().add(new XYChart.Data<>(time, amount));
                    lblCurrentPrice.setText("Giá hiện tại: " + fmt.format((long) amount) + "đ");

                    // Giới hạn 20 điểm gần nhất
                    if (priceSeries.getData().size() > 20) {
                        priceSeries.getData().remove(0);
                    }
                });
            }
        };
        SocketClient.getInstance().setBroadcastCallback(broadcastHandler);
    }

    @FXML
    private void onBack() {
        SocketClient.getInstance().setBroadcastCallback(null);
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    getClass().getResource("/Fxml/Client/Bidder/AuctionDetail.fxml"));
            javafx.scene.Node view = loader.load();
            AuctionDetailController controller = loader.getController();
            controller.setAuctionId(auctionId);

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