package com.build.ecom.Controllers.Admin;

import com.build.ecom.App;
import com.build.ecom.Models.Seller.Auction;
import com.build.ecom.Models.Seller.Product;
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
    @FXML private VBox productsContent;
    @FXML private VBox reportsContent;
    @FXML private VBox settingsContent;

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

    // ---- Products Table ----
    @FXML private TableView<Product> productsTable;
    @FXML private TableColumn<Product, String> colProdId, colProdName, colProdCategory, colProdCondition, colProdSeller, colProdDesc;
    @FXML private TextField productSearchField;

    // ---- Reports Elements ----
    @FXML private TableView<Auction> reportsTable;
    @FXML private TableColumn<Auction, String> colRepId, colRepProduct, colRepSeller, colRepCurrentPrice, colRepStatus;
    @FXML private Label repTotalRevenue, repCommission, repSoldCount, repAvgPrice;

    // ---- Settings Elements ----
    @FXML private TextField setAppNameField;
    @FXML private TextField setServerPortField;
    @FXML private CheckBox setMaintenanceCheck;
    @FXML private ComboBox<String> setCommissionCombo;
    @FXML private VBox maintenanceTimeBox;
    @FXML private TextField setMaintenanceEndTimeField;

    // ---- Sidebar elements ----
    @FXML private VBox sidebar;
    @FXML private Label sidebarLogo;
    @FXML private Label sidebarTagline;
    @FXML private Button btnLogout;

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
        setupProductsTable();
        setupReportsTable();

        // Auction filter combo
        auctionFilterCombo.getItems().addAll("Tất cả", "ACTIVE", "ENDED", "CANCELLED", "SOLD");
        auctionFilterCombo.getSelectionModel().selectFirst();
        auctionFilterCombo.setOnAction(e -> loadAuctionsTable(auctionFilterCombo.getValue()));

        // Initialize settings combo
        setCommissionCombo.getItems().addAll("2%", "5%", "10%", "15%");
        setCommissionCombo.getSelectionModel().select("5%");

        if (maintenanceTimeBox != null && setMaintenanceCheck != null) {
            maintenanceTimeBox.visibleProperty().bind(setMaintenanceCheck.selectedProperty());
            maintenanceTimeBox.managedProperty().bind(setMaintenanceCheck.selectedProperty());
        }

        if (sidebar != null) {
            sidebar.sceneProperty().addListener((obsScene, oldScene, newScene) -> {
                if (newScene != null) {
                    newScene.widthProperty().addListener((obsWidth, oldWidth, newWidth) -> {
                        double width = newWidth.doubleValue();
                        boolean narrow = width < 850;
                        if (narrow) {
                            sidebar.setPrefWidth(70);
                            sidebar.setMinWidth(70);
                            sidebarLogo.setText("🏷️");
                            if (sidebarTagline != null) {
                                sidebarTagline.setVisible(false);
                                sidebarTagline.setManaged(false);
                            }
                            btnDashboard.setText("📊");
                            btnUsers.setText("👥");
                            btnAuctions.setText("🔨");
                            btnProducts.setText("📦");
                            btnReports.setText("📈");
                            btnSettings.setText("⚙️");
                            if (btnLogout != null) btnLogout.setText("🚪");
                        } else {
                            sidebar.setPrefWidth(220);
                            sidebar.setMinWidth(220);
                            sidebarLogo.setText("🏷️ eCom");
                            if (sidebarTagline != null) {
                                sidebarTagline.setVisible(true);
                                sidebarTagline.setManaged(true);
                            }
                            btnDashboard.setText("📊  Dashboard");
                            btnUsers.setText("👥  Quản lý người dùng");
                            btnAuctions.setText("🔨  Quản lý đấu giá");
                            btnProducts.setText("📦  Quản lý sản phẩm");
                            btnReports.setText("📈  Báo cáo & thống kê");
                            btnSettings.setText("⚙️  Cài đặt");
                            if (btnLogout != null) btnLogout.setText("🚪  Đăng xuất");
                        }
                    });
                }
            });
        }

        // Load dashboard by default
        showDashboard();
    }

    // =================== NAVIGATION ===================

    private void hideAllPanels() {
        dashboardContent.setVisible(false); dashboardContent.setManaged(false);
        usersContent.setVisible(false);     usersContent.setManaged(false);
        auctionsContent.setVisible(false);  auctionsContent.setManaged(false);
        productsContent.setVisible(false);  productsContent.setManaged(false);
        reportsContent.setVisible(false);   reportsContent.setManaged(false);
        settingsContent.setVisible(false);  settingsContent.setManaged(false);
    }

    @FXML
    public void showDashboard() {
        setActiveNav(btnDashboard);
        pageTitle.setText("Dashboard");
        hideAllPanels();
        dashboardContent.setVisible(true);  dashboardContent.setManaged(true);
        loadDashboardStats();
        loadRecentAuctions();
    }

    @FXML
    public void showUsers() {
        setActiveNav(btnUsers);
        pageTitle.setText("Quản lý người dùng");
        hideAllPanels();
        usersContent.setVisible(true);      usersContent.setManaged(true);
        loadUsersTable(null);
    }

    @FXML
    public void showAuctions() {
        setActiveNav(btnAuctions);
        pageTitle.setText("Quản lý phiên đấu giá");
        hideAllPanels();
        auctionsContent.setVisible(true);   auctionsContent.setManaged(true);
        loadAuctionsTable("Tất cả");
    }

    @FXML
    public void showProducts() {
        setActiveNav(btnProducts);
        pageTitle.setText("Quản lý sản phẩm");
        hideAllPanels();
        productsContent.setVisible(true);   productsContent.setManaged(true);
        loadProductsTable(null);
    }

    @FXML
    public void showReports() {
        setActiveNav(btnReports);
        pageTitle.setText("Báo cáo & Thống kê");
        hideAllPanels();
        reportsContent.setVisible(true);    reportsContent.setManaged(true);
        loadReportsData();
    }

    @FXML
    public void showSettings() {
        setActiveNav(btnSettings);
        pageTitle.setText("Cài đặt");
        hideAllPanels();
        settingsContent.setVisible(true);   settingsContent.setManaged(true);

        new Thread(() -> {
            try {
                java.util.Map<String, String> configs = ServiceProvider.getUserService().getSystemConfigs();
                javafx.application.Platform.runLater(() -> {
                    if (configs.containsKey("app_name")) {
                        setAppNameField.setText(configs.get("app_name"));
                    }
                    if (configs.containsKey("server_port")) {
                        setServerPortField.setText(configs.get("server_port"));
                    }
                    if (configs.containsKey("maintenance_enabled")) {
                        setMaintenanceCheck.setSelected("true".equalsIgnoreCase(configs.get("maintenance_enabled")));
                    }
                    if (configs.containsKey("maintenance_end_time")) {
                        setMaintenanceEndTimeField.setText(configs.get("maintenance_end_time"));
                    }
                    if (configs.containsKey("commission_rate")) {
                        setCommissionCombo.getSelectionModel().select(configs.get("commission_rate"));
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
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

        // Custom premium warning alert
        Alert confirm = new Alert(Alert.AlertType.WARNING);
        confirm.setTitle("Xác nhận xóa người dùng");
        confirm.setHeaderText("Cảnh báo: Xóa tài khoản người dùng");
        confirm.setContentText("Bạn có chắc chắn muốn xóa tài khoản \"" + user.getName() + "\" (" + user.getEmail() + ")?\n" +
                "Hành động này sẽ vô hiệu hóa và loại bỏ người dùng khỏi hệ thống.");

        ButtonType btnYes = new ButtonType("Đồng ý xóa", ButtonBar.ButtonData.OK_DONE);
        ButtonType btnNo = new ButtonType("Hủy bỏ", ButtonBar.ButtonData.CANCEL_CLOSE);
        confirm.getButtonTypes().setAll(btnYes, btnNo);

        // Premium styling using inline styles matching our theme
        DialogPane dialogPane = confirm.getDialogPane();
        dialogPane.setStyle(
            "-fx-background-color: #FAFBF7; " +
            "-fx-font-family: 'Inter', 'Segoe UI', sans-serif;"
        );
        dialogPane.lookup(".content.label").setStyle("-fx-text-fill: #5D6154; -fx-font-size: 13px;");
        dialogPane.lookup(".header-panel").setStyle("-fx-background-color: #FEEBEB; -fx-padding: 14;");
        if (dialogPane.lookup(".header-panel .label") != null) {
            dialogPane.lookup(".header-panel .label").setStyle("-fx-text-fill: #A73B21; -fx-font-weight: bold; -fx-font-size: 15px;");
        }

        confirm.showAndWait().ifPresent(btn -> {
            if (btn == btnYes) {
                new Thread(() -> {
                    try {
                        ServiceProvider.getUserService().deleteUser(user.getId());
                        javafx.application.Platform.runLater(() -> {
                            loadUsersTable(userSearchField.getText());
                            // Show success info alert
                            Alert success = new Alert(Alert.AlertType.INFORMATION);
                            success.setTitle("Thành công");
                            success.setHeaderText(null);
                            success.setContentText("Đã xóa người dùng \"" + user.getName() + "\" thành công!");
                            success.getDialogPane().setStyle(
                                "-fx-background-color: #FAFBF7; " +
                                "-fx-font-family: 'Inter', 'Segoe UI', sans-serif;"
                            );
                            success.show();
                        });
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

    private void setupProductsTable() {
        colProdId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colProdName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getName()));
        colProdCategory.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCategory()));
        colProdCondition.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getCondition()));
        colProdSeller.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSellerName() != null ? d.getValue().getSellerName() : "—"));
        colProdDesc.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getDescription() != null ? d.getValue().getDescription() : "—"));
    }

    private void setupReportsTable() {
        colRepId.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getId())));
        colRepProduct.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getProductName()));
        colRepSeller.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSellerName()));
        colRepCurrentPrice.setCellValueFactory(d -> new SimpleStringProperty(currencyFmt.format((long) d.getValue().getCurrentPrice()) + "đ"));
        colRepStatus.setCellValueFactory(d -> new SimpleStringProperty(translateStatus(d.getValue().getStatus())));
    }

    private void loadProductsTable(String searchText) {
        new Thread(() -> {
            try {
                List<Product> list = ServiceProvider.getProductService().getAllProducts();
                if (searchText != null && !searchText.isBlank()) {
                    String low = searchText.toLowerCase();
                    list = list.stream()
                            .filter(p -> p.getName().toLowerCase().contains(low)
                                    || p.getCategory().toLowerCase().contains(low)
                                    || (p.getSellerName() != null && p.getSellerName().toLowerCase().contains(low)))
                            .toList();
                }
                final List<Product> finalList = list;
                javafx.application.Platform.runLater(() -> productsTable.setItems(FXCollections.observableArrayList(finalList)));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    @FXML
    private void handleProductSearch() {
        loadProductsTable(productSearchField.getText());
    }

    @FXML
    private void loadReportsData() {
        new Thread(() -> {
            try {
                List<Auction> list = ServiceProvider.getProductService().getAllAuctions();
                
                // Calculate SOLD metrics
                List<Auction> soldAuctions = list.stream()
                        .filter(a -> "SOLD".equals(a.getStatus()))
                        .toList();
                
                double totalVolume = soldAuctions.stream()
                        .mapToDouble(Auction::getCurrentPrice)
                        .sum();
                double commission = totalVolume * 0.10; // 10% commission fee
                int soldCount = soldAuctions.size();
                double avgPrice = soldCount > 0 ? (totalVolume / soldCount) : 0.0;

                javafx.application.Platform.runLater(() -> {
                    repTotalRevenue.setText(currencyFmt.format((long) totalVolume) + "đ");
                    repCommission.setText(currencyFmt.format((long) commission) + "đ");
                    repSoldCount.setText(String.valueOf(soldCount));
                    repAvgPrice.setText(currencyFmt.format((long) avgPrice) + "đ");
                    reportsTable.setItems(FXCollections.observableArrayList(soldAuctions));
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    @FXML
    private void handleSaveSettings() {
        String appName = setAppNameField.getText().trim();
        String port = setServerPortField.getText().trim();
        boolean maint = setMaintenanceCheck.isSelected();
        String maintEndTime = setMaintenanceEndTimeField.getText().trim();
        String comm = setCommissionCombo.getValue();

        if (appName.isEmpty() || port.isEmpty()) {
            showAlert("Vui lòng nhập đầy đủ thông tin cài đặt.");
            return;
        }

        if (maint && maintEndTime.isEmpty()) {
            showAlert("Vui lòng nhập thời gian kết thúc bảo trì.");
            return;
        }

        if (maint) {
            try {
                java.time.LocalDateTime.parse(maintEndTime.replace(" ", "T"));
            } catch (Exception e) {
                showAlert("Định dạng ngày giờ không hợp lệ. Vui lòng nhập theo định dạng: yyyy-MM-dd HH:mm:ss");
                return;
            }
        }

        new Thread(() -> {
            try {
                java.util.Map<String, String> configs = new java.util.HashMap<>();
                configs.put("app_name", appName);
                configs.put("server_port", port);
                configs.put("maintenance_enabled", String.valueOf(maint));
                configs.put("maintenance_end_time", maintEndTime);
                configs.put("commission_rate", comm);

                boolean success = ServiceProvider.getUserService().saveSystemConfigs(configs);
                javafx.application.Platform.runLater(() -> {
                    if (success) {
                        Alert alert = new Alert(Alert.AlertType.INFORMATION,
                                "Lưu cài đặt thành công!\n\n" +
                                "• Tên ứng dụng: " + appName + "\n" +
                                "• Cổng Server: " + port + "\n" +
                                "• Chế độ bảo trì: " + (maint ? "BẬT (đến " + maintEndTime + ")" : "TẮT") + "\n" +
                                "• Chiết khấu sàn: " + comm,
                                ButtonType.OK);
                        alert.setTitle("Thành công");
                        alert.setHeaderText("Cấu hình hệ thống đã cập nhật");
                        alert.getDialogPane().setStyle("-fx-font-family: 'Inter', 'Segoe UI', sans-serif;");
                        alert.showAndWait();
                    } else {
                        showAlert("Lưu cài đặt thất bại.");
                    }
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> showAlert("Lỗi: " + e.getMessage()));
            }
        }).start();
    }
}
