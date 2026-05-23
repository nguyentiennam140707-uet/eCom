package com.build.ecom.Controllers;

import java.net.URL;
import java.util.ResourceBundle;

import com.build.ecom.Models.User;
import com.build.ecom.Services.SessionService;
import com.build.ecom.Services.UserService;
import com.build.ecom.Views.ViewFactory;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class LoginController implements Initializable {

    // ===== Mode State =====
    private boolean isLoginMode = true;

    // ===== Title =====
    @FXML
    private Label formTitle;

    // ===== Login Form =====
    @FXML
    private VBox loginForm;

    @FXML
    private TextField loginEmail;

    @FXML
    private PasswordField loginPassword;

    @FXML
    private ComboBox<String> roleCombo;

    @FXML
    private Label loginError;

    // ===== Register Form =====
    @FXML
    private VBox registerForm;

    @FXML
    private TextField regName;

    @FXML
    private TextField regEmail;

    @FXML
    private PasswordField regPassword;

    @FXML
    private ComboBox<String> regRoleCombo;

    @FXML
    private Label regError;

    // ===== Tab Buttons =====
    @FXML
    private Button btnTab;

    @FXML
    private Label noteText;

    @Override
    public void initialize(URL url, ResourceBundle rb) {

        roleCombo.getItems().addAll("BIDDER", "SELLER", "ADMIN");
        roleCombo.getSelectionModel().selectFirst();

        regRoleCombo.getItems().addAll("BIDDER", "SELLER");
        regRoleCombo.getSelectionModel().selectFirst();

        updateModeUI();
    }

    // ===== Update UI =====
    private void updateModeUI() {

        loginForm.setVisible(isLoginMode);
        loginForm.setManaged(isLoginMode);

        registerForm.setVisible(!isLoginMode);
        registerForm.setManaged(!isLoginMode);

        if (isLoginMode) {

            formTitle.setText("Đăng nhập");
            btnTab.setText("Đăng ký");
            btnTab.getStyleClass().setAll("tab-btn-active");
            noteText.setText("Bạn chưa có tài khoản ?");

        } else {

            formTitle.setText("Đăng ký");
            btnTab.setText("Đăng nhập");
            btnTab.getStyleClass().setAll("tab-btn-active");
            noteText.setText("Bạn đã có tài khoản ?");
        }
    }

    // ===== Switch Tabs =====
    @FXML
    private void switchState() {
        isLoginMode = !isLoginMode;
        updateModeUI();
    }

    // ===== Login =====
    @FXML
    private void handleLogin() {

        String email = loginEmail.getText().trim();
        String password = loginPassword.getText();
        String role = roleCombo.getValue();

        if (email.isEmpty() || password.isEmpty() || role == null) {
            loginError.setText("⚠ Vui lòng điền đầy đủ thông tin.");
            return;
        }

        try {

            User user = UserService.login(email, password, role);

            if (user == null) {
                loginError.setText("❌ Email, mật khẩu hoặc vai trò không đúng.");
                return;
            }

            SessionService.setCurrentUser(user);

            switch (user.getRole()) {

                case ADMIN ->
                        ViewFactory.getInstance().showAdmin();

                case SELLER, BIDDER ->
                        ViewFactory.getInstance().showClient();

                default ->
                        loginError.setText("❌ Vai trò không hợp lệ.");
            }

        } catch (Exception e) {

            loginError.setText("❌ Lỗi hệ thống: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ===== Register =====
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

        try {

            boolean ok = UserService.register(name, email, password, role);

            if (ok) {

                regError.setStyle("-fx-text-fill: #2E7D32;");
                regError.setText("✅ Đăng ký thành công! Hãy đăng nhập.");

                regName.clear();
                regEmail.clear();
                regPassword.clear();

                new Thread(() -> {

                    try {
                        Thread.sleep(1200);
                    } catch (InterruptedException ignored) {
                    }

                    javafx.application.Platform.runLater(() -> {
                        isLoginMode = true;
                        updateModeUI();
                    });

                }).start();

            } else {

                regError.setText("❌ Email đã được sử dụng.");
            }

        } catch (Exception e) {

            regError.setText("❌ Lỗi: " + e.getMessage());
            e.printStackTrace();
        }
    }
}