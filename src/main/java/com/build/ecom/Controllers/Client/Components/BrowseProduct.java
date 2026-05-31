package com.build.ecom.Controllers.Client.Components;

import com.build.ecom.Models.Seller.Auction;
import com.build.ecom.Services.ServiceProvider;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;

import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

public class BrowseProduct implements Initializable {

    // ── FXML nodes ───────────────────────────────────────────────────────────
    @FXML private TextField  searchField;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private ComboBox<String> sortFilter;
    @FXML private FlowPane   productGrid;
    @FXML private Label      statusLabel;
    @FXML private Label      totalLabel;

    // ── State ────────────────────────────────────────────────────────────────
    /** Danh sách đầy đủ từ DB, không thay đổi sau khi load */
    private List<Auction> allAuctions = new ArrayList<>();
    /** Danh sách controllers đang dùng (để dừng countdown khi refresh) */
    private final List<ProductCard> activeCards = new ArrayList<>();
    /** Realtime listener để tự động cập nhật sản phẩm mới */
    private java.util.function.Consumer<com.build.ecom.common.dto.Response> newAuctionListener;

    // ── Lifecycle ────────────────────────────────────────────────────────────

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Khởi tạo bộ lọc danh mục
        categoryFilter.setItems(FXCollections.observableArrayList(
                "Tất cả", "Điện tử", "Thời trang", "Đồ gia dụng", "Xe cộ", "Game & Hobby"
        ));
        categoryFilter.setValue("Tất cả");

        // Khởi tạo bộ lọc trạng thái
        statusFilter.setItems(FXCollections.observableArrayList(
                "Đang diễn ra", "Đã kết thúc", "Tất cả"
        ));
        statusFilter.setValue("Đang diễn ra");

        // Khởi tạo bộ lọc sắp xếp
        sortFilter.setItems(FXCollections.observableArrayList(
                "Mới nhất", "Giá tăng dần", "Giá giảm dần",
                "Kết thúc sớm nhất", "Nhiều lượt bid nhất"
        ));
        sortFilter.setValue("Mới nhất");

        // Load dữ liệu trên background thread để không block UI
        loadAuctionsAsync();

        // Đăng ký nhận sự kiện phát sóng phiên đấu giá mới thời gian thực từ Server
        if (com.build.ecom.Services.ServiceProvider.isSocketMode()) {
            newAuctionListener = response -> {
                if (com.build.ecom.common.constant.ServerConstants.BROADCAST_NEW_AUCTION.equals(response.getAction())) {
                    System.out.println("[BROWSE-PRODUCT] Nhận sự kiện có đấu giá mới qua Broadcast! Tự động cập nhật danh sách...");
                    Platform.runLater(this::loadAuctionsAsync);
                }
            };
            com.build.ecom.client.network.SocketClient.getInstance().addBroadcastListener(newAuctionListener);
        }
    }

    // ── Data loading ─────────────────────────────────────────────────────────

    private void loadAuctionsAsync() {
        showStatus("⏳ Đang tải sản phẩm...");
        productGrid.getChildren().clear();

        Thread worker = new Thread(() -> {
            try {
                List<Auction> data = ServiceProvider.getProductService().getAllAuctions();
                Platform.runLater(() -> {
                    allAuctions = data;
                    applyFilter();
                });
            } catch (Exception e) {
                Platform.runLater(() ->
                        showStatus("❌ Không thể tải sản phẩm: " + e.getMessage()));
                e.printStackTrace();
            }
        });
        worker.setDaemon(true);
        worker.start();
    }

    // ── Filter & Sort ────────────────────────────────────────────────────────

    @FXML
    private void handleFilterChange() {
        applyFilter();
    }

    @FXML
    private void handleClearFilter() {
        searchField.clear();
        categoryFilter.setValue("Tất cả");
        statusFilter.setValue("Đang diễn ra");
        sortFilter.setValue("Mới nhất");
        applyFilter();
    }

    @FXML
    private void handleRefresh() {
        stopAllCountdowns();
        loadAuctionsAsync();
    }

    private void applyFilter() {
        String query    = searchField.getText().trim().toLowerCase();
        String category = categoryFilter.getValue();
        String statusVal = statusFilter.getValue();
        String sort     = sortFilter.getValue();

        // 1. Lọc
        List<Auction> filtered = allAuctions.stream()
                .filter(a -> {
                    boolean matchName = query.isEmpty()
                            || a.getProductName().toLowerCase().contains(query);
                    boolean matchCat = "Tất cả".equals(category)
                            || category == null
                            || category.equals(a.getCategory());
                    boolean matchStatus = true;
                    if ("Đang diễn ra".equals(statusVal)) {
                        matchStatus = "ACTIVE".equals(a.getStatus()) && a.getEndTime() != null && java.time.LocalDateTime.now().isBefore(a.getEndTime());
                    } else if ("Đã kết thúc".equals(statusVal)) {
                        matchStatus = !"ACTIVE".equals(a.getStatus()) || a.getEndTime() == null || java.time.LocalDateTime.now().isAfter(a.getEndTime());
                    }
                    return matchName && matchCat && matchStatus;
                })
                .collect(Collectors.toList());

        // 2. Sắp xếp
        if (sort != null) {
            Comparator<Auction> comparator = switch (sort) {
                case "Giá tăng dần"      -> Comparator.comparingDouble(Auction::getCurrentPrice);
                case "Giá giảm dần"      -> Comparator.comparingDouble(Auction::getCurrentPrice).reversed();
                case "Kết thúc sớm nhất" -> Comparator.comparing(Auction::getEndTime,
                        Comparator.nullsLast(Comparator.naturalOrder()));
                case "Nhiều lượt bid nhất" -> Comparator.comparingInt(Auction::getBidCount).reversed();
                default                  -> Comparator.comparingInt(Auction::getId).reversed(); // Mới nhất
            };
            filtered.sort(comparator);
        }

        // 3. Render
        renderCards(filtered);

        // 4. Cập nhật tổng
        totalLabel.setText(filtered.size() + " sản phẩm");
    }

    // ── Rendering ────────────────────────────────────────────────────────────

    private void renderCards(List<Auction> auctions) {
        stopAllCountdowns();
        productGrid.getChildren().clear();
        statusLabel.setVisible(false);
        statusLabel.setManaged(false);

        if (auctions.isEmpty()) {
            showStatus("🔍 Không tìm thấy sản phẩm nào.");
            return;
        }

        for (Auction auction : auctions) {
            try {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/Fxml/Client/ProductCard.fxml"));
                Node card = loader.load();

                ProductCard controller = loader.getController();
                controller.setOnAuctionSold(() -> {
                    activeCards.remove(controller);
                    updateTotalLabel();
                });
                controller.setAuction(auction);
                activeCards.add(controller);

                productGrid.getChildren().add(card);
            } catch (IOException e) {
                System.err.println("Không thể tải ProductCard: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void showStatus(String msg) {
        statusLabel.setText(msg);
        statusLabel.setVisible(true);
        statusLabel.setManaged(true);
    }

    private void updateTotalLabel() {
        long visibleCount = productGrid.getChildren().stream()
                .filter(Node::isVisible)
                .count();
        totalLabel.setText(visibleCount + " sản phẩm");
    }

    private void stopAllCountdowns() {
        activeCards.forEach(ProductCard::stopCountdown);
        activeCards.clear();
        
        // Hủy đăng ký listener khi đổi tab hoặc dọn dẹp view
        if (newAuctionListener != null && com.build.ecom.Services.ServiceProvider.isSocketMode()) {
            com.build.ecom.client.network.SocketClient.getInstance().removeBroadcastListener(newAuctionListener);
            newAuctionListener = null;
        }
    }
}
