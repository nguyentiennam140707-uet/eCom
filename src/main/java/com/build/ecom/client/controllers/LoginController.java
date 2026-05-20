package com.build.ecom.client.controllers;

import com.build.ecom.client.ClientApp;
import com.build.ecom.client.service.ClientServiceProxy;
import com.build.ecom.client.session.SessionStore;
import com.build.ecom.common.dto.Response;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.Map;
import java.util.ResourceBundle;

/**
 * Login/Register controller phía client.
 * Gọi server qua SocketClient thay vì truy cập DB trực tiếp.
 */
public class LoginController implements Initializable {

    @FXML private VBox loginForm;
    @FXML private TextField loginEmail;
    @FXML private PasswordField loginPassword;
    @FXML private ComboBox<String> roleCombo;
    @FXML private Label loginError;

    @FXML private VBox registerForm;
    @FXML private TextField regName;
    @FXML private TextField regEmail;
    @FXML private PasswordField regPassword;
    @FXML private ComboBox<String> regRoleCombo;
    @FXML private Label regError;

    @FXML private Button btnTabLogin;
    @FXML private Button btnTabRegister;

    private final ClientServiceProxy service = ClientApp.getService();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        roleCombo.getItems().addAll("BIDDER", "SELLER", "ADMIN");
        roleCombo.getSelectionModel().selectFirst();

        regRoleCombo.getItems().addAll("BIDDER", "SELLER");
        regRoleCombo.getSelectionModel().selectFirst();
    }

    @FXML
    private void switchToLogin() {
        loginForm.setVisible(true);
        loginForm.setManaged(true);
        registerForm.setVisible(false);
        registerForm.setManaged(false);
        btnTabLogin.getStyleClass().add("tab-selector-btn-active");
        btnTabRegister.getStyleClass().remove("tab-selector-btn-active");
    }

    @FXML
    private void switchToRegister() {
        loginForm.setVisible(false);
        loginForm.setManaged(false);
        registerForm.setVisible(true);
        registerForm.setManaged(true);
        btnTabRegister.getStyleClass().add("tab-selector-btn-active");
        btnTabLogin.getStyleClass().remove("tab-selector-btn-active");
    }

    @SuppressWarnings("unchecked")
    @FXML
    private void handleLogin() {
        String email = loginEmail.getText().trim();
        String password = loginPassword.getText();
        String role = roleCombo.getValue();

        if (email.isEmpty() || password.isEmpty() || role == null) {
            loginError.setText("⚠ Vui lòng điền đầy đủ thông tin.");
            return;
        }

        loginError.setText("Đang đăng nhập...");

        new Thread(() -> {
            try {
                Response response = service.login(email, password, role);

                Platform.runLater(() -> {
                    if (response.isSuccess()) {
                        Map<String, Object> user = (Map<String, Object>) response.getData();
                        String userRole = (String) user.get("role");

                        // Lưu thông tin user vào session
                        SessionStore.getInstance().setUser(user);

                        try {
                            switch (userRole) {
                                case "ADMIN" -> ClientApp.showAdmin();
                                case "SELLER", "BIDDER" -> ClientApp.showClient();
                                default -> loginError.setText("❌ Vai trò không hợp lệ.");
                            }
                        } catch (Exception e) {
                            loginError.setText("❌ Lỗi: " + e.getMessage());
                        }
                    } else {
                        loginError.setText("❌ " + response.getMessage());
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> loginError.setText("❌ Lỗi kết nối: " + e.getMessage()));
            }
        }).start();
    }

    @FXML
    private void handleRegister() {
        String name = regName.getText().trim();
        String email = regEmail.getText().trim();
        String password = regPassword.getText();
        String role = regRoleCombo.getValue();

        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || role == null) {
            regError.setText("⚠ Vui lòng điền đầy đủ thông tin.");
            return;
        }
        if (password.length() < 6) {
            regError.setText("⚠ Mật khẩu phải ít nhất 6 ký tự.");
            return;
        }

        regError.setText("Đang đăng ký...");

        new Thread(() -> {
            try {
                Response response = service.register(name, email, password, role);

                Platform.runLater(() -> {
                    if (response.isSuccess()) {
                        regError.setStyle("-fx-text-fill: #2E7D32;");
                        regError.setText("✅ Đăng ký thành công! Hãy đăng nhập.");
                        regName.clear();
                        regEmail.clear();
                        regPassword.clear();
                        new Thread(() -> {
                            try { Thread.sleep(1200); } catch (InterruptedException ignored) {}
                            Platform.runLater(this::switchToLogin);
                        }).start();
                    } else {
                        regError.setText("❌ " + response.getMessage());
                    }
                });
            } catch (Exception e) {
                Platform.runLater(() -> regError.setText("❌ Lỗi kết nối: " + e.getMessage()));
            }
        }).start();
    }
}