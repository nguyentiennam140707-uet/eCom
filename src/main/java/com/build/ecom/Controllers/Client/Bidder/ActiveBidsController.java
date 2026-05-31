package com.build.ecom.Controllers.Client.Bidder;

import com.build.ecom.Models.Bidder.Bid;
import com.build.ecom.Models.Seller.Auction;
import com.build.ecom.Services.ServiceProvider;
import com.build.ecom.Services.SessionService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.net.URL;
import java.text.NumberFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller cho trang "Đang đặt giá" - hiển thị các phiên mà bidder đang winning.
 */
public class ActiveBidsController implements Initializable {

    @FXML private TableView<Map<String, Object>> activeBidsTable;
    @FXML private TableColumn<Map<String, Object>, String> colAuctionId, colProductName,
            colCurrentPrice, colStatus, colEndTime;

    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupTable();
        loadActiveBids();
    }

    private void setupTable() {
        colAuctionId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("auctionId"))));
        colProductName.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("productName", ""))));
        colCurrentPrice.setCellValueFactory(d -> {
            Object v = d.getValue().get("currentPrice");
            double price = v instanceof Number ? ((Number) v).doubleValue() : 0;
            return new SimpleStringProperty(fmt.format((long) price) + "đ");
        });
        colStatus.setCellValueFactory(d -> {
            String status = String.valueOf(d.getValue().getOrDefault("status", ""));
            String display = switch (status) {
                case "ACTIVE" -> "🟢 Đang diễn ra";
                case "SOLD" -> "✅ Đã bán";
                case "FINISHED" -> "✅ Đã bán";
                case "ENDED" -> "⚫ Kết thúc";
                default -> status;
            };
            return new SimpleStringProperty(display);
        });
        colEndTime.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("endTime", ""))));
    }

    private void loadActiveBids() {
        if (SessionService.getCurrentUser() == null) return;
        int bidderId = SessionService.getCurrentUser().getId();

        new Thread(() -> {
            try {
                // Lấy tất cả bids của bidder
                List<Bid> bids = ServiceProvider.getBidService().getBidsByBidder(bidderId);
                
                // Lọc ra các bid đang winning (isWinning = true)
                Set<Integer> winningAuctionIds = bids.stream()
                        .filter(Bid::isWinning)
                        .map(Bid::getAuctionId)
                        .collect(Collectors.toSet());
                
                // Lấy thông tin auction cho mỗi winning bid
                List<Map<String, Object>> activeBids = new ArrayList<>();
                for (int auctionId : winningAuctionIds) {
                    try {
                        Auction auction = ServiceProvider.getProductService().getAuctionById(auctionId);
                        if (auction != null) {
                            Map<String, Object> item = new HashMap<>();
                            item.put("auctionId", auction.getId());
                            item.put("productName", auction.getProductName());
                            item.put("currentPrice", auction.getCurrentPrice());
                            item.put("status", auction.getStatus());
                            item.put("endTime", auction.getEndTime() != null ? 
                                    auction.getEndTime().toString().replace("T", " ") : "—");
                            activeBids.add(item);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                
                Platform.runLater(() -> activeBidsTable.setItems(FXCollections.observableArrayList(activeBids)));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
}