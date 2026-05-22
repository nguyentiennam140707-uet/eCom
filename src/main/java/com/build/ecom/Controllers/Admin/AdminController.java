package com.build.ecom.Controllers.Admin;

import com.build.ecom.Services.SocketClient;
import com.google.gson.JsonObject;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

public class AdminController {

    @FXML
    private VBox contentArea;

    private ObservableList<String> users;
    private SocketClient socketClient;

    public void initialize() {
        users = FXCollections.observableArrayList(
                "admin1", "user1", "admin2", "user2"
        );

        // Khởi tạo SocketClient và định nghĩa callback xử lý thông điệp realtime từ Server
        socketClient = new SocketClient(this::handleServerMessage);
        socketClient.connect();
    }

    // Xử lý gói tin nhận từ Server
    private void handleServerMessage(JsonObject jsonMsg) {
        if (jsonMsg.has("action") && jsonMsg.get("action").getAsString().equals("BROADCAST_NEW_BID")) {
            int productId = jsonMsg.get("productId").getAsInt();
            String bidder = jsonMsg.get("bidder").getAsString();
            double newPrice = jsonMsg.get("newPrice").getAsDouble();

            // Hiển thị thông báo hoặc cập nhật giao diện JavaFX realtime
            System.out.println("[AdminUI] Phát hiện đặt giá mới realtime! Sản phẩm ID: " + productId 
                    + " | Người đặt: " + bidder + " | Giá mới: " + newPrice);
            
            // Ví dụ hiển thị một thông báo nổi trên UI
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Thông báo đấu giá Realtime");
            alert.setHeaderText("Có lượt đặt giá mới!");
            alert.setContentText(String.format("Sản phẩm ID: %d vừa được đặt giá %.2f bởi người dùng '%s'", 
                    productId, newPrice, bidder));
            alert.show();
        }
    }

    // Dashboard
    @FXML
    public void showDashboard() {
        contentArea.getChildren().clear();

        Label totalUsers = new Label("Total Users: " + users.size());
        Label totalAdmins = new Label("Total Admins: " +
                users.stream().filter(u -> u.contains("admin")).count());

        contentArea.getChildren().addAll(totalUsers, totalAdmins);
    }

    // Accounts
    @FXML
    public void showAccounts() {
        contentArea.getChildren().clear();

        ListView<String> list = new ListView<>(users);

        Button deleteBtn = new Button("Delete");
        deleteBtn.setOnAction(e -> {
            String selected = list.getSelectionModel().getSelectedItem();
            if (selected != null) {
                users.remove(selected);
            }
        });

        contentArea.getChildren().addAll(list, deleteBtn);
    }

    // Admins
    @FXML
    public void showAdmins() {
        contentArea.getChildren().clear();

        ListView<String> list = new ListView<>();
        list.setItems(users.filtered(u -> u.contains("admin")));

        contentArea.getChildren().add(list);
    }
}