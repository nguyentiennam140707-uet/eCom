package com.build.ecom.Controllers.Client;

import com.build.ecom.Views.ViewFactory;
import com.build.ecom.Services.SessionService;
import com.build.ecom.Services.WalletService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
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
        loadView("/Fxml/Client/BrowseProducts.fxml");
        statusLabel.setText("Trang chủ");
    }

    @FXML
    public void showBidder() {
        loadView("/Fxml/Client/Bidder/BidderView.fxml");
        statusLabel.setText("Bidder Dashboard");
    }

    @FXML
    public void showSeller() {
        loadView("/Fxml/Client/Seller/SellerView.fxml");
        statusLabel.setText("Seller Dashboard");
    }

    @FXML
    public void handleSearch() {
        String query = searchField.getText().trim();
        if (!query.isEmpty()) {
            // Load browse and pass query (extend BrowseProductsController)
            loadView("/Fxml/Client/BrowseProducts.fxml");
            statusLabel.setText("Tìm kiếm: " + query);
        }
    }

    @FXML
    public void handleLogout() {
        SessionService.logout();
        try { ViewFactory.getInstance().showLogin(); } catch (Exception e) { e.printStackTrace(); }
    }

    // ---- Helper ----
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
}
