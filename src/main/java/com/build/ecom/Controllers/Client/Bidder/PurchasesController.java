package com.build.ecom.Controllers.Client.Bidder;

import com.build.ecom.Services.DatabaseService;
import com.build.ecom.Services.SessionService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;

import java.net.URL;
import java.sql.*;
import java.text.NumberFormat;
import java.util.*;

public class PurchasesController implements Initializable {

    @FXML private TableView<Map<String, Object>> purchasesTable;
    @FXML private TableColumn<Map<String, Object>, String> colProduct, colPrice,
            colSeller, colStatus, colTime;

    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        setupTable();
        loadData();
    }

    private void setupTable() {
        colProduct.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("productName", ""))));
        colPrice.setCellValueFactory(d -> {
            Object v = d.getValue().get("finalPrice");
            double price = v instanceof Number ? ((Number) v).doubleValue() : 0;
            return new SimpleStringProperty(fmt.format((long) price) + "đ");
        });
        colSeller.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("sellerName", "—"))));
        colStatus.setCellValueFactory(d -> {
            String status = String.valueOf(d.getValue().getOrDefault("status", ""));
            String display = switch (status) {
                case "PENDING" -> "⏳ Chờ xử lý";
                case "CONFIRMED" -> "✅ Đã xác nhận";
                case "SHIPPED" -> "🚚 Đang giao";
                case "DELIVERED" -> "📦 Đã nhận";
                case "CANCELLED" -> "❌ Đã hủy";
                default -> status;
            };
            return new SimpleStringProperty(display);
        });
        colTime.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getOrDefault("createdAt", ""))));
    }

    private void loadData() {
        if (SessionService.getCurrentUser() == null) return;
        int buyerId = SessionService.getCurrentUser().getId();

        new Thread(() -> {
            try {
                List<Map<String, Object>> items = getPurchases(buyerId);
                Platform.runLater(() -> purchasesTable.setItems(FXCollections.observableArrayList(items)));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private List<Map<String, Object>> getPurchases(int buyerId) throws SQLException {
        List<Map<String, Object>> list = new ArrayList<>();
        try (Connection conn = DatabaseService.getConnection()) {
            PreparedStatement ps = conn.prepareStatement(
                    "SELECT o.*, p.name as product_name, u.name as seller_name " +
                    "FROM orders o " +
                    "JOIN auctions a ON o.auction_id = a.id " +
                    "JOIN products p ON a.product_id = p.id " +
                    "LEFT JOIN users u ON o.seller_id = u.id " +
                    "WHERE o.buyer_id = ? " +
                    "ORDER BY o.created_at DESC");
            ps.setInt(1, buyerId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("productName", rs.getString("product_name"));
                row.put("finalPrice", rs.getDouble("final_price"));
                row.put("sellerName", rs.getString("seller_name"));
                row.put("status", rs.getString("status"));
                row.put("createdAt", rs.getString("created_at"));
                list.add(row);
            }
        }
        return list;
    }
}