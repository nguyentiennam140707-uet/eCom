package com.build.ecom.Controllers.Client;

import com.build.ecom.Views.ViewFactory;
import com.build.ecom.Services.SessionService;
import com.build.ecom.Services.WalletService;
import com.build.ecom.Services.ServiceProvider;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;

import java.net.URL;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.ResourceBundle;

public class ClientController implements Initializable {

    @FXML private StackPane mainContent;
    @FXML private Label userNameLabel;
    @FXML private Label statusLabel;
    @FXML private Label walletLabel;
    @FXML private TextField searchField;
    @FXML private Button btnHome, btnBidder, btnSeller;
    @FXML private javafx.scene.layout.HBox topbar;
    @FXML private Button btnLogout;

    private static ClientController instance;
    private final NumberFormat fmt = NumberFormat.getInstance(new Locale("vi", "VN"));

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        instance = this;
        if (SessionService.getCurrentUser() != null) {
            userNameLabel.setText("👤 " + SessionService.getCurrentUser().getName());
            loadWalletBalance();
        }
        // Load home (browse products) by default
        goHome();

        // Responsive topbar listener
        if (topbar != null) {
            topbar.sceneProperty().addListener((obsScene, oldScene, newScene) -> {
                if (newScene != null) {
                    newScene.widthProperty().addListener((obsWidth, oldWidth, newWidth) -> {
                        double width = newWidth.doubleValue();
                        boolean narrow = width < 850;
                        if (narrow) {
                            btnHome.setText("🏠");
                            btnBidder.setText("🔨");
                            btnSeller.setText("📦");
                            if (btnLogout != null) btnLogout.setText("🚪");
                            if (searchField != null) searchField.setPrefWidth(120);
                            if (userNameLabel != null) {
                                userNameLabel.setVisible(false);
                                userNameLabel.setManaged(false);
                            }
                        } else {
                            btnHome.setText("Trang chủ");
                            btnBidder.setText("Đấu giá");
                            btnSeller.setText("Bán hàng");
                            if (btnLogout != null) btnLogout.setText("Đăng xuất");
                            if (searchField != null) searchField.setPrefWidth(320);
                            if (userNameLabel != null) {
                                userNameLabel.setVisible(true);
                                userNameLabel.setManaged(true);
                            }
                        }
                    });
                }
            });
        }
    }

    /** Gọi từ bất kỳ đâu để refresh số dư ví trên topbar */
    public static void refreshWalletBalance() {
        if (instance != null) {
            instance.loadWalletBalance();
        }
    }

    /** Load số dư ví từ server và hiển thị trên topbar */
    private void loadWalletBalance() {
        int userId = SessionService.getCurrentUser().getId();
        new Thread(() -> {
            try {
                double balance = WalletService.getBalance(userId);
                Platform.runLater(() -> walletLabel.setText("💵 " + fmt.format((long) balance) + "đ"));
            } catch (Exception e) {
                // silently ignore
            }
        }).start();
    }

    @FXML
    public void goHome() {
        if (checkMaintenanceRedirect()) return;
        loadView("/Fxml/Client/BrowseProducts.fxml");
        statusLabel.setText("Trang chủ");
        setActiveNav(btnHome);
    }

    @FXML
    public void showBidder() {
        if (checkMaintenanceRedirect()) return;
        loadView("/Fxml/Client/Bidder/BidderView.fxml");
        statusLabel.setText("Bidder Dashboard");
        setActiveNav(btnBidder);
    }

    @FXML
    public void showSeller() {
        if (checkMaintenanceRedirect()) return;
        loadView("/Fxml/Client/Seller/SellerView.fxml");
        statusLabel.setText("Seller Dashboard");
        setActiveNav(btnSeller);
    }

    @FXML
    public void handleSearch() {
        String query = searchField.getText().trim();
        if (!query.isEmpty()) {
            // Load browse and pass query (extend BrowseProductsController)
            loadView("/Fxml/Client/BrowseProducts.fxml");
            statusLabel.setText("Tìm kiếm: " + query);
            setActiveNav(btnHome);
        }
    }

    @FXML
    public void handleLogout() {
        SessionService.logout();
        try { ViewFactory.getInstance().showLogin(); } catch (Exception e) { e.printStackTrace(); }
    }

    // ---- Helpers ----

    private void setActiveNav(Button active) {
        for (Button b : new Button[]{btnHome, btnBidder, btnSeller}) {
            if (b == null) continue;
            b.getStyleClass().remove("btn-link-active");
        }
        if (active != null) active.getStyleClass().add("btn-link-active");
    }

    private void loadView(String fxmlPath) {
        try {
            URL resource = getClass().getResource(fxmlPath);
            if (resource == null) {
                System.err.println("FXML not found: " + fxmlPath);
                return;
            }
            Node view = FXMLLoader.load(resource);
            mainContent.getChildren().setAll(view);
        } catch (Exception e) {
            e.printStackTrace();
            statusLabel.setText("Lỗi tải trang: " + e.getMessage());
        }
    }

    private boolean checkMaintenanceRedirect() {
        if (SessionService.isAdmin()) return false;
        try {
            java.util.Map<String, String> configs = ServiceProvider.getUserService().getSystemConfigs();
            if ("true".equalsIgnoreCase(configs.get("maintenance_enabled"))) {
                String endTimeStr = configs.get("maintenance_end_time");
                if (endTimeStr != null && !endTimeStr.isBlank()) {
                    java.time.LocalDateTime endTime = java.time.LocalDateTime.parse(
                        endTimeStr.replace(" ", "T")
                    );
                    if (java.time.LocalDateTime.now().isBefore(endTime)) {
                        Platform.runLater(() -> {
                            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
                            alert.setTitle("Hệ thống bảo trì");
                            alert.setHeaderText("Hệ thống đang bảo trì");
                            alert.setContentText("Hệ thống hiện đang được bảo trì để nâng cấp và cải thiện dịch vụ.\n" +
                                               "Thời gian dự kiến hoàn tất: " + endTimeStr + ".\n" +
                                               "Vui lòng quay lại sau. Xin cảm ơn!");
                            alert.getDialogPane().setStyle("-fx-font-family: 'Inter', 'Segoe UI', sans-serif;");
                            alert.showAndWait();
                            
                            SessionService.logout();
                            try {
                                ViewFactory.getInstance().showLogin();
                            } catch (Exception ex) {
                                ex.printStackTrace();
                            }
                        });
                        return true;
                    }
                }
            }
        } catch (Exception e) {
            // ignore
        }
        return false;
    }
}
