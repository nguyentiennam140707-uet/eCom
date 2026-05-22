package com.build.ecom.Controllers.Admin;

import com.build.ecom.App;
import com.build.ecom.Models.Seller.Auction;
import com.build.ecom.Models.Status;
import com.build.ecom.Models.User;
import com.build.ecom.Views.ViewFactory;
import com.build.ecom.Services.SessionService;
import com.build.ecom.Services.ServiceProvider;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;

import java.net.URL;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

public class AdminController implements Initializable {

    // ---- Sidebar nav ----
    @FXML private Button btnDashboard, btnUsers, btnAuctions, btnProducts, btnReports, btnSettings;
    @FXML private Label pageTitle;
    @FXML private Label adminNameLabel;

    // ---- Content panels ----
    @FXML private VBox dashboardContent;
    @FXML private VBox usersContent;
    @FXML private VBox auctionsContent;

    // ---- Dashboard stats ----
    @FXML private Label statUsers, statAuctions, statProducts, statRevenue;

    // ---- Dashboard recent auctions table ----
    @FXML private TableView<Auction> recentAuctionsTable;
    @FXML private TableColumn<Auction, String> colAuctionId, colAuctionName,
            colAuctionSeller, colAuctionBid, colAuctionStatus, colAuctionEnd;

    // ---- Users table ----
    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, String> colUserId, colUserName,
            colUserEmail, colUserRole, colUserStatus, colUserActions;
    @FXML private TextField userSearchField;

    // ---- Auctions table ----
    @FXML private TableView<Auction> auctionsTable;
    @FXML private TableColumn<Auction, String> colAucId, colAucProduct,
            colAucSeller, colAucStart, colAucCurrent, colAucEnd, colAucStatusCol;
    @FXML private ComboBox<String> auctionFilterCombo;

    private final NumberFormat currencyFmt = NumberFormat.getInstance(new Locale("vi", "VN"));

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Set admin name
        if (SessionService.getCurrentUser() != null) {
            adminNameLabel.setText("👤 " + SessionService.getCurrentUser().getName());
        }

        // Setup table columns
        setupRecentAuctionsTable();
        setupUsersTable();
        setupAuctionsTable();

        // Auction filter combo
        auctionFilterCombo.getItems().addAll("Tất cả", "ACTIVE", "ENDED", "CANCELLED", "SOLD");
        auctionFilterCombo.getSelectionModel().selectFirst();
        auctionFilterCombo.setOnAction(e -> loadAuctionsTable(auctionFilterCombo.getValue()));

        // Load dashboard by default
        showDashboard();
    }

    // =================== NAVIGATION ===================

    @FXML
    public void showDashboard() {
        setActiveNav(btnDashboard);
        pageTitle.setText("Dashboard");
        dashboardContent.setVisible(true);  dashboardContent.setManaged(true);
        usersContent.setVisible(false);     usersContent.setManaged(false);
        auctionsContent.setVisible(false);  auctionsContent.setManaged(false);
        loadDashboardStats();
        loadRecentAuctions();
    }

    @FXML
    public void showUsers() {
        setActiveNav(btnUsers);
        pageTitle.setText("Quản lý người dùng");
        dashboardContent.setVisible(false); dashboardContent.setManaged(false);
        usersContent.setVisible(true);      usersContent.setManaged(true);
        auctionsContent.setVisible(false);  auctionsContent.setManaged(false);
        loadUsersTable(null);
    }

    @FXML
    public void showAuctions() {
        setActiveNav(btnAuctions);
        pageTitle.setText("Quản lý phiên đấu giá");
        dashboardContent.setVisible(false); dashboardContent.setManaged(false);
        usersContent.setVisible(false);     usersContent.setManaged(false);
        auctionsContent.setVisible(true);   auctionsContent.setManaged(true);
        loadAuctionsTable("Tất cả");
    }

    @FXML
    public void showProducts() {
        showDashboard(); // Extend later
    }

    @FXML
    public void showReports() {
        showDashboard(); // Extend later
    }

    @FXML
    public void showSettings() {
        showDashboard(); // Extend later
    }

    @FXML
    public void handleLogout() {
        SessionService.logout();
        try { ViewFactory.getInstance().showLogin(); } catch (Exception e) { e.printStackTrace(); }
    }

    // =================== DATA LOADING ===================

    private void loadDashboardStats() {
        new Thread(() -> {
            try {
                int userCount = ServiceProvider.getUserService().getUserCount();
                int auctionCount = ServiceProvider.getProductService().getAuctionCount();
                int productCount = ServiceProvider.getProductService().getProductCount();
                double rev = ServiceProvider.getProductService().getTotalRevenue();
                
                javafx.application.Platform.runLater(() -> {
                    statUsers.setText(String.valueOf(userCount));
                    statAuctions.setText(String.valueOf(auctionCount));
                    statProducts.setText(String.valueOf(productCount));
                    statRevenue.setText(currencyFmt.format((long) rev) + "đ");
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void loadRecentAuctions() {
        new Thread(() -> {
            try {
                List<Auction> list = ServiceProvider.getProductService().getAllAuctions();
                ObservableList<Auction> data = FXCollections.observableArrayList(
                        list.subList(0, Math.min(list.size(), 10))
                );
                javafx.application.Platform.runLater(() -> recentAuctionsTable.setItems(data));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void loadUsersTable(String searchText) {
        new Thread(() -> {
            try {
                List<User> users = ServiceProvider.getUserService().getAllUsers();
                if (searchText != null && !searchText.isBlank()) {
                    String low = searchText.toLowerCase();
                    users = users.stream()
                            .filter(u -> u.getName().toLowerCase().contains(low)
                                    || u.getEmail().toLowerCase().contains(low))
                            .toList();
                }
                final List<User> finalUsers = users;
                javafx.application.Platform.runLater(() -> usersTable.setItems(FXCollections.observableArrayList(finalUsers)));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void loadAuctionsTable(String statusFilter) {
        new Thread(() -> {
            try {
                List<Auction> list = ServiceProvider.getProductService().getAllAuctions();
                if (statusFilter != null && !statusFilter.equals("Tất cả")) {
                    list = list.stream()
                            .filter(a -> a.getStatus().equals(statusFilter))
                            .toList();
                }
                final List<Auction> finalList = list;
                javafx.application.Platform.runLater(() -> auctionsTable.setItems(FXCollections.observableArrayList(finalList)));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    // =================== TABLE SETUP ===================

    private void setupRecentAuctionsTable() {
        colAuctionId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colAuctionName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getProductName()));
        colAuctionSeller.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSellerName()));
        colAuctionBid.setCellValueFactory(d ->
                new SimpleStringProperty(currencyFmt.format((long) d.getValue().getCurrentPrice()) + "đ"));
        colAuctionStatus.setCellValueFactory(d -> new SimpleStringProperty(translateStatus(d.getValue().getStatus())));
        colAuctionEnd.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEndTime() != null ? d.getValue().getEndTime().toString().replace("T", " ") : "—"
        ));
    }

    private void setupUsersTable() {
        colUserId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colUserName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        colUserEmail.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmail()));
        colUserRole.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getRole().name()));
        colUserStatus.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus().name()));
        colUserActions.setCellFactory(col -> new TableCell<>() {
            private final Button banBtn  = new Button("Ban");
            private final Button delBtn  = new Button("Xóa");
            private final HBox   box     = new HBox(6, banBtn, delBtn);

            {
                banBtn.getStyleClass().add("admin-action-btn");
                delBtn.getStyleClass().add("admin-delete-btn");

                banBtn.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
                    toggleBan(u);
                });
                delBtn.setOnAction(e -> {
                    User u = getTableView().getItems().get(getIndex());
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
        colAucId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colAucProduct.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getProductName()));
        colAucSeller.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSellerName()));
        colAucStart.setCellValueFactory(d ->
                new SimpleStringProperty(currencyFmt.format((long) d.getValue().getStartingPrice()) + "đ"));
        colAucCurrent.setCellValueFactory(d ->
                new SimpleStringProperty(currencyFmt.format((long) d.getValue().getCurrentPrice()) + "đ"));
        colAucEnd.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEndTime() != null ? d.getValue().getEndTime().toString().replace("T", " ") : "—"
        ));
        colAucStatusCol.setCellValueFactory(d -> new SimpleStringProperty(translateStatus(d.getValue().getStatus())));
    }

    // =================== ACTIONS ===================

    @FXML
    private void handleUserSearch() {
        loadUsersTable(userSearchField.getText());
    }

    private void toggleBan(User user) {
        if ("ADMIN".equals(user.getRole())) {
            showAlert("Không thể ban tài khoản Admin.");
            return;
        }
        Status newStatus = Status.ACTIVE == user.getStatus() ? Status.BANNED : Status.ACTIVE;
        new Thread(() -> {
            try {
                ServiceProvider.getUserService().updateUserStatus(user.getId(), newStatus);
                javafx.application.Platform.runLater(() -> loadUsersTable(userSearchField.getText()));
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> showAlert("Lỗi: " + e.getMessage()));
            }
        }).start();
    }

    private void confirmDelete(User user) {
        if ("ADMIN".equals(user.getRole())) {
            showAlert("Không thể xóa tài khoản Admin.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Xóa người dùng \"" + user.getName() + "\"?",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Xác nhận xóa");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                new Thread(() -> {
                    try {
                        ServiceProvider.getUserService().deleteUser(user.getId());
                        javafx.application.Platform.runLater(() -> loadUsersTable(userSearchField.getText()));
                    } catch (Exception e) {
                        javafx.application.Platform.runLater(() -> showAlert("Lỗi: " + e.getMessage()));
                    }
                }).start();
            }
        });
    }

    // =================== HELPERS ===================

    private void setActiveNav(Button active) {
        for (Button b : new Button[]{btnDashboard, btnUsers, btnAuctions, btnProducts, btnReports, btnSettings}) {
            if (b == null) continue;
            b.getStyleClass().remove("sidebar-btn-active");
        }
        if (active != null) active.getStyleClass().add("sidebar-btn-active");
    }

    private String translateStatus(String s) {
        return switch (s == null ? "" : s) {
            case "ACTIVE"    -> "🟢 Đang diễn ra";
            case "ENDED"     -> "⚫ Kết thúc";
            case "SOLD"      -> "✅ Đã bán";
            case "CANCELLED" -> "❌ Đã hủy";
            default -> s;
        };
    }

    private void showAlert(String msg) {
        new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK).showAndWait();
    }
}
