package com.build.ecom.client.controllers.admin;

import com.build.ecom.client.ClientApp;
import com.build.ecom.client.service.ClientServiceProxy;
import com.build.ecom.client.session.SessionStore;
import com.build.ecom.common.dto.Response;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.text.NumberFormat;
import java.util.*;

/**
 * Admin controller phía client socket.
 * Gọi server qua ClientServiceProxy thay vì truy cập DB trực tiếp.
 */
public class AdminController implements Initializable {

    @FXML private Button btnDashboard, btnUsers, btnAuctions, btnProducts, btnReports, btnSettings;
    @FXML private Label pageTitle;
    @FXML private Label adminNameLabel;

    @FXML private VBox dashboardContent;
    @FXML private VBox usersContent;
    @FXML private VBox auctionsContent;

    @FXML private Label statUsers, statAuctions, statProducts, statRevenue;

    @FXML private TableView<Map<String, Object>> recentAuctionsTable;
    @FXML private TableColumn<Map<String, Object>, String> colAuctionId, colAuctionName,
            colAuctionSeller, colAuctionBid, colAuctionStatus, colAuctionEnd;

    @FXML private TableView<Map<String, Object>> usersTable;
    @FXML private TableColumn<Map<String, Object>, String> colUserId, colUserName,
            colUserEmail, colUserRole, colUserStatus, colUserActions;
    @FXML private TextField userSearchField;

    @FXML private TableView<Map<String, Object>> auctionsTable;
    @FXML private TableColumn<Map<String, Object>, String> colAucId, colAucProduct,
            colAucSeller, colAucStart, colAucCurrent, colAucEnd, colAucStatusCol;
    @FXML private ComboBox<String> auctionFilterCombo;

    private final NumberFormat currencyFmt = NumberFormat.getInstance(new Locale("vi", "VN"));
    private final ClientServiceProxy service = ClientApp.getService();
    private List<Map<String, Object>> allUsers = new ArrayList<>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        SessionStore session = SessionStore.getInstance();
        if (session.isLoggedIn()) {
            adminNameLabel.setText("\uD83D\uDC64 " + session.getUserName());
        }

        setupRecentAuctionsTable();
        setupUsersTable();
        setupAuctionsTable();

        auctionFilterCombo.getItems().addAll("Tất cả", "ACTIVE", "ENDED", "CANCELLED", "SOLD");
        auctionFilterCombo.getSelectionModel().selectFirst();
        auctionFilterCombo.setOnAction(e -> loadAuctionsTable(auctionFilterCombo.getValue()));

        showDashboard();
    }

    @FXML
    public void showDashboard() {
        setActiveNav(btnDashboard);
        pageTitle.setText("Dashboard");
        dashboardContent.setVisible(true); dashboardContent.setManaged(true);
        usersContent.setVisible(false); usersContent.setManaged(false);
        auctionsContent.setVisible(false); auctionsContent.setManaged(false);
        loadDashboardStats();
        loadRecentAuctions();
    }

    @FXML
    public void showUsers() {
        setActiveNav(btnUsers);
        pageTitle.setText("Quản lý người dùng");
        dashboardContent.setVisible(false); dashboardContent.setManaged(false);
        usersContent.setVisible(true); usersContent.setManaged(true);
        auctionsContent.setVisible(false); auctionsContent.setManaged(false);
        loadUsersTable(null);
    }

    @FXML
    public void showAuctions() {
        setActiveNav(btnAuctions);
        pageTitle.setText("Quản lý phiên đấu giá");
        dashboardContent.setVisible(false); dashboardContent.setManaged(false);
        usersContent.setVisible(false); usersContent.setManaged(false);
        auctionsContent.setVisible(true); auctionsContent.setManaged(true);
        loadAuctionsTable("Tất cả");
    }

    @FXML public void showProducts() { showDashboard(); }
    @FXML public void showReports() { showDashboard(); }
    @FXML public void showSettings() { showDashboard(); }

    @FXML
    public void handleLogout() {
        SessionStore.getInstance().clear();
        try { ClientApp.showLogin(); } catch (Exception e) { e.printStackTrace(); }
    }

    private void loadDashboardStats() {
        new Thread(() -> {
            try {
                Response resp = service.getStats();
                if (resp.isSuccess()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> stats = (Map<String, Object>) resp.getData();
                    Platform.runLater(() -> {
                        statUsers.setText(String.valueOf(((Number) stats.get("userCount")).intValue()));
                        statAuctions.setText(String.valueOf(((Number) stats.get("auctionCount")).intValue()));
                        statProducts.setText(String.valueOf(((Number) stats.get("productCount")).intValue()));
                        double rev = ((Number) stats.get("totalRevenue")).doubleValue();
                        statRevenue.setText(currencyFmt.format((long) rev) + "đ");
                    });
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private void loadRecentAuctions() {
        new Thread(() -> {
            try {
                Response resp = service.getAllAuctions();
                if (resp.isSuccess()) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> list = (List<Map<String, Object>>) resp.getData();
                    Platform.runLater(() -> {
                        recentAuctionsTable.setItems(FXCollections.observableArrayList(
                                list.subList(0, Math.min(list.size(), 10))));
                    });
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private void loadUsersTable(String searchText) {
        new Thread(() -> {
            try {
                Response resp = service.getAllUsers();
                if (resp.isSuccess()) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> users = (List<Map<String, Object>>) resp.getData();
                    allUsers = users;
                    if (searchText != null && !searchText.isBlank()) {
                        String low = searchText.toLowerCase();
                        users = users.stream()
                                .filter(u -> ((String) u.get("name")).toLowerCase().contains(low)
                                        || ((String) u.get("email")).toLowerCase().contains(low))
                                .toList();
                    }
                    List<Map<String, Object>> finalUsers = users;
                    Platform.runLater(() -> usersTable.setItems(FXCollections.observableArrayList(finalUsers)));
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private void loadAuctionsTable(String statusFilter) {
        new Thread(() -> {
            try {
                Response resp = service.getAllAuctions();
                if (resp.isSuccess()) {
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> list = (List<Map<String, Object>>) resp.getData();
                    if (statusFilter != null && !statusFilter.equals("Tất cả")) {
                        list = list.stream()
                                .filter(a -> statusFilter.equals(a.get("status")))
                                .toList();
                    }
                    List<Map<String, Object>> finalList = list;
                    Platform.runLater(() -> auctionsTable.setItems(FXCollections.observableArrayList(finalList)));
                }
            } catch (Exception e) { e.printStackTrace(); }
        }).start();
    }

    private void setupRecentAuctionsTable() {
        colAuctionId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("id"))));
        colAuctionName.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("productName")));
        colAuctionSeller.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("sellerName")));
        colAuctionBid.setCellValueFactory(d -> new SimpleStringProperty(
                currencyFmt.format(((Number) d.getValue().get("currentPrice")).longValue()) + "đ"));
        colAuctionStatus.setCellValueFactory(d -> new SimpleStringProperty(translateStatus((String) d.getValue().get("status"))));
        colAuctionEnd.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("endTime")));
    }

    private void setupUsersTable() {
        colUserId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("id"))));
        colUserName.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("name")));
        colUserEmail.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("email")));
        colUserRole.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("role")));
        colUserStatus.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("status")));
        colUserActions.setCellFactory(col -> new TableCell<>() {
            private final Button banBtn = new Button("Ban");
            private final Button delBtn = new Button("Xóa");
            private final HBox box = new HBox(6, banBtn, delBtn);
            {
                banBtn.getStyleClass().add("admin-action-btn");
                delBtn.getStyleClass().add("admin-delete-btn");
                banBtn.setOnAction(e -> {
                    Map<String, Object> u = getTableView().getItems().get(getIndex());
                    toggleBan(u);
                });
                delBtn.setOnAction(e -> {
                    Map<String, Object> u = getTableView().getItems().get(getIndex());
                    confirmDelete(u);
                });
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });
    }

    private void setupAuctionsTable() {
        colAucId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("id"))));
        colAucProduct.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("productName")));
        colAucSeller.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("sellerName")));
        colAucStart.setCellValueFactory(d -> new SimpleStringProperty(
                currencyFmt.format(((Number) d.getValue().get("startingPrice")).longValue()) + "đ"));
        colAucCurrent.setCellValueFactory(d -> new SimpleStringProperty(
                currencyFmt.format(((Number) d.getValue().get("currentPrice")).longValue()) + "đ"));
        colAucEnd.setCellValueFactory(d -> new SimpleStringProperty((String) d.getValue().get("endTime")));
        colAucStatusCol.setCellValueFactory(d -> new SimpleStringProperty(translateStatus((String) d.getValue().get("status"))));
    }

    @FXML
    private void handleUserSearch() {
        loadUsersTable(userSearchField.getText());
    }

    private void toggleBan(Map<String, Object> user) {
        if ("ADMIN".equals(user.get("role"))) {
            showAlert("Không thể ban tài khoản Admin.");
            return;
        }
        String newStatus = "ACTIVE".equals(user.get("status")) ? "BANNED" : "ACTIVE";
        int userId = ((Number) user.get("id")).intValue();
        new Thread(() -> {
            Response resp = service.updateUserStatus(userId, newStatus);
            if (resp.isSuccess()) {
                Platform.runLater(() -> loadUsersTable(userSearchField.getText()));
            }
        }).start();
    }

    private void confirmDelete(Map<String, Object> user) {
        if ("ADMIN".equals(user.get("role"))) {
            showAlert("Không thể xóa tài khoản Admin.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Xóa người dùng \"" + user.get("name") + "\"?",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Xác nhận xóa");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                int userId = ((Number) user.get("id")).intValue();
                new Thread(() -> {
                    Response resp = service.deleteUser(userId);
                    if (resp.isSuccess()) {
                        Platform.runLater(() -> loadUsersTable(userSearchField.getText()));
                    }
                }).start();
            }
        });
    }

    private void setActiveNav(Button active) {
        for (Button b : new Button[]{btnDashboard, btnUsers, btnAuctions, btnProducts, btnReports, btnSettings}) {
            if (b == null) continue;
            b.getStyleClass().remove("sidebar-btn-active");
        }
        if (active != null) active.getStyleClass().add("sidebar-btn-active");
    }

    private String translateStatus(String s) {
        return switch (s == null ? "" : s) {
            case "ACTIVE" -> "\uD83D\uDFE2 Đang diễn ra";
            case "ENDED" -> "⚫ Kết thúc";
            case "FINISHED" -> "\u2705 Đã bán";
            case "CANCELLED" -> "❌ Đã hủy";
            default -> s;
        };
    }

    private void showAlert(String msg) {
        new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK).showAndWait();
    }
}