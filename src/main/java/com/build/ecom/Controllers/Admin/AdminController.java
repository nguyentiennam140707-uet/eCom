package com.build.ecom.Controllers.Admin;

import com.build.ecom.server.DatabaseManager;
import com.build.ecom.Services.SocketClient;
import com.google.gson.JsonObject;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.application.Platform;

public class AdminController {

    @FXML private VBox contentArea;
    private SocketClient socketClient;

    @FXML
    public void initialize() {
        try {
            socketClient = new SocketClient(this::handleServerMessage);
            socketClient.connect();
        } catch (Exception e) {
            System.err.println("Không kết nối được socket server: " + e.getMessage());
        }
        showDashboard(); // Mặc định mở Dashboard
    }

    private void handleServerMessage(JsonObject jsonMsg) {
        if (jsonMsg.has("action") && jsonMsg.get("action").getAsString().equals("BROADCAST_NEW_BID")) {
            int productId = jsonMsg.get("productId").getAsInt();
            String bidder = jsonMsg.get("bidder").getAsString();
            double newPrice = jsonMsg.get("newPrice").getAsDouble();

            System.out.println("[AdminUI] Phát hiện đặt giá mới realtime! Sản phẩm ID: " + productId 
                    + " | Người đặt: " + bidder + " | Giá mới: " + newPrice);
            
            Platform.runLater(() -> {
                showDashboard(); // Refresh statistics on new bid
                
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Thông báo đấu giá Realtime");
                alert.setHeaderText("Có lượt đặt giá mới!");
                alert.setContentText(String.format("Sản phẩm ID: %d vừa được đặt giá %.2f bởi người dùng '%s'", 
                        productId, newPrice, bidder));
                alert.show();
            });
        }
    }

    @FXML
    public void showDashboard() {
        contentArea.getChildren().clear();
        contentArea.setSpacing(15);

        int totalUsers    = DatabaseManager.getTotalUsers();
        int totalProducts = DatabaseManager.getTotalProducts();
        int totalBids     = DatabaseManager.getTotalBids();
        int totalOrders   = DatabaseManager.getTotalOrders();
        double revenue    = DatabaseManager.getTotalRevenue();

        Label title = new Label("📊 Báo cáo thống kê tổng quan");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        GridPane grid = new GridPane();
        grid.setHgap(15); grid.setVgap(15);
        grid.setPadding(new javafx.geometry.Insets(10));

        grid.add(statCard("👤 Người dùng", String.valueOf(totalUsers), "#3498db"), 0, 0);
        grid.add(statCard("📦 Sản phẩm",  String.valueOf(totalProducts), "#2ecc71"), 1, 0);
        grid.add(statCard("🔨 Lượt đặt giá", String.valueOf(totalBids), "#e67e22"), 0, 1);
        grid.add(statCard("🛒 Đơn hàng",  String.valueOf(totalOrders), "#9b59b6"), 1, 1);
        grid.add(statCard("💰 Doanh thu hoàn thành",
                String.format("%,.0f VNĐ", revenue), "#e74c3c"), 0, 2, 2, 1);

        Label recentTitle = new Label("🕐 Lịch sử đặt giá gần đây");
        recentTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #555;");

        TableView<String[]> table = buildRecentBidsTable();

        contentArea.getChildren().addAll(title, grid, new Separator(), recentTitle, table);
    }

    @FXML
    public void showAccounts() {
        contentArea.getChildren().clear();
        Label title = new Label("👥 Quản lý tài khoản người dùng");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        contentArea.getChildren().add(title);
        
        // Show table of users from DB
        TableView<String[]> table = new TableView<>();
        TableColumn<String[], String> colUser = col("Tên đăng nhập", 0, 200);
        TableColumn<String[], String> colRole = col("Vai trò", 1, 200);
        table.getColumns().addAll(colUser, colRole);

        java.util.List<String[]> userList = new java.util.ArrayList<>();
        try (java.sql.Connection conn = DatabaseManager.getConnection();
             java.sql.Statement stmt = conn.createStatement();
             java.sql.ResultSet rs = stmt.executeQuery("SELECT username, role FROM users")) {
            while (rs.next()) {
                userList.add(new String[]{rs.getString("username"), rs.getString("role")});
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        table.setItems(FXCollections.observableArrayList(userList));
        contentArea.getChildren().addAll(table);
    }

    @FXML
    public void showAdmins() {
        contentArea.getChildren().clear();
        Label title = new Label("🔑 Tài khoản Quản Trị Viên");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        contentArea.getChildren().add(title);

        TableView<String[]> table = new TableView<>();
        TableColumn<String[], String> colUser = col("Tên đăng nhập", 0, 200);
        TableColumn<String[], String> colRole = col("Vai trò", 1, 200);
        table.getColumns().addAll(colUser, colRole);

        java.util.List<String[]> adminList = new java.util.ArrayList<>();
        try (java.sql.Connection conn = DatabaseManager.getConnection();
             java.sql.Statement stmt = conn.createStatement();
             java.sql.ResultSet rs = stmt.executeQuery("SELECT username, role FROM users WHERE role='ADMIN'")) {
            while (rs.next()) {
                adminList.add(new String[]{rs.getString("username"), rs.getString("role")});
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        table.setItems(FXCollections.observableArrayList(adminList));
        contentArea.getChildren().addAll(table);
    }

    @FXML
    public void showProducts() {
        contentArea.getChildren().clear();
        Label title = new Label("📦 Danh sách sản phẩm đấu giá");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        TableView<String[]> table = new TableView<>();
        TableColumn<String[], String> colId    = col("ID",      0, 60);
        TableColumn<String[], String> colName  = col("Tên SP",  1, 280);
        TableColumn<String[], String> colPrice = col("Giá hiện tại", 2, 150);
        TableColumn<String[], String> colBidder= col("Người đặt cao nhất", 3, 180);
        table.getColumns().addAll(colId, colName, colPrice, colBidder);
        table.setItems(FXCollections.observableArrayList(DatabaseManager.getAllProducts()));

        contentArea.getChildren().addAll(title, table);
    }

    private VBox statCard(String label, String value, String color) {
        VBox card = new VBox(5);
        card.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 10; " +
                      "-fx-padding: 18; -fx-min-width: 180; -fx-alignment: CENTER;");
        Label lbl = new Label(label);
        lbl.setStyle("-fx-text-fill: white; -fx-font-size: 13px;");
        Label val = new Label(value);
        val.setStyle("-fx-text-fill: white; -fx-font-size: 22px; -fx-font-weight: bold;");
        card.getChildren().addAll(lbl, val);
        return card;
    }

    private TableView<String[]> buildRecentBidsTable() {
        TableView<String[]> table = new TableView<>();
        table.getColumns().addAll(
            col("Người đặt", 0, 150),
            col("Sản phẩm",  1, 250),
            col("Giá đặt",   2, 120),
            col("Thời gian", 3, 200)
        );
        table.setItems(FXCollections.observableArrayList(
                DatabaseManager.getRecentBids(10)));
        table.setMaxHeight(220);
        return table;
    }

    private TableColumn<String[], String> col(String header, int idx, double width) {
        TableColumn<String[], String> c = new TableColumn<>(header);
        c.setCellValueFactory(d ->
            new javafx.beans.property.SimpleStringProperty(d.getValue()[idx]));
        c.setPrefWidth(width);
        return c;
    }
}