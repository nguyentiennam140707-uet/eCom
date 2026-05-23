package com.build.ecom.client.controllers;

import com.build.ecom.client.ClientApp;
import com.build.ecom.client.session.SessionStore;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Client main controller phía client socket.
 * Chứa navigation sidebar và load các sub-views.
 */
public class ClientController implements Initializable {

    @FXML private StackPane mainContent;
    @FXML private Label userNameLabel;
    @FXML private Label statusLabel;
    @FXML private TextField searchField;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        SessionStore session = SessionStore.getInstance();
        if (session.isLoggedIn()) {
            userNameLabel.setText("\uD83D\uDC64 " + session.getUserName());
            // Phân biệt role để load giao diện đúng
            if (session.isSeller()) {
                showSeller();
                return;
            } else if (session.isBidder()) {
                showBidder();
                return;
            }
        }
        goHome();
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
            loadView("/Fxml/Client/BrowseProducts.fxml");
            statusLabel.setText("Tìm kiếm: " + query);
        }
    }

    @FXML
    public void handleLogout() {
        SessionStore.getInstance().clear();
        try { ClientApp.showLogin(); } catch (Exception e) { e.printStackTrace(); }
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
}