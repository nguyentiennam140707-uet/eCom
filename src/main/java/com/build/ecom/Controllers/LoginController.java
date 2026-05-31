package com.build.ecom.Controllers;

import com.build.ecom.Views.ViewFactory;
import com.build.ecom.Models.User;
import com.build.ecom.Services.SessionService;
import com.build.ecom.Services.ServiceProvider;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;

import java.net.URL;
import java.util.ResourceBundle;

public class LoginController implements Initializable {

    // --- Login Form ---
    @FXML private VBox loginForm;
    @FXML private TextField loginEmail;
    @FXML private PasswordField loginPassword;
    @FXML private ComboBox<String> roleCombo;
    @FXML private Label loginError;

    // --- Register Form ---
    @FXML private ScrollPane registerForm;
    @FXML private TextField regName;
    @FXML private TextField regEmail;
    @FXML private PasswordField regPassword;
    @FXML private ComboBox<String> regRoleCombo;
    @FXML private Label regError;

    // --- Tab buttons ---
    @FXML private Button btnTabLogin;
    @FXML private Button btnTabRegister;

    @FXML private HBox rootContainer;
    @FXML private VBox leftPanel;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        roleCombo.getItems().addAll("User", "Admin");
        roleCombo.getSelectionModel().selectFirst();

        regRoleCombo.getItems().addAll("User");
        regRoleCombo.getSelectionModel().selectFirst();

        if (rootContainer != null && leftPanel != null) {
            rootContainer.widthProperty().addListener((obs, oldVal, newVal) -> {
                double w = newVal.doubleValue();
                if (w < 750) {
                    leftPanel.setVisible(false);
                    leftPanel.setManaged(false);
                } else {
                    leftPanel.setVisible(true);
                    leftPanel.setManaged(true);
                }
            });
        }
    }

    // ---- Tab switching ----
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

    // ---- Login Handler ----
    @FXML
    private void handleLogin() {
        String email = loginEmail.getText().trim();
        String password = loginPassword.getText();
        String role = mapRole(roleCombo.getValue());

        if (email.isEmpty() || password.isEmpty() || role == null) {
            loginError.setText("⚠ Vui lòng điền đầy đủ thông tin.");
            return;
        }
        if (!isValidEmail(email)) {
            loginError.setText("⚠ Email không đúng định dạng.");
            return;
        }
        if (password.length() < 8) {
            loginError.setText("⚠ Mật khẩu phải có ít nhất 8 ký tự.");
            return;
        }

        loginError.setText("Đang đăng nhập...");

        new Thread(() -> {
            try {
                User user = ServiceProvider.getUserService().login(email, password, role);
                javafx.application.Platform.runLater(() -> {
                    if (user == null) {
                        loginError.setText("❌ Email, mật khẩu hoặc vai trò không đúng.");
                        return;
                    }

                    SessionService.setCurrentUser(user);

                    // Route based on role
                    try {
                        switch (user.getRole()) {
                            case ADMIN  -> ViewFactory.getInstance().showAdmin();
                            case SELLER,
                                 BIDDER -> ViewFactory.getInstance().showClient();
                            default       -> loginError.setText("❌ Vai trò không hợp lệ.");
                        }
                    } catch (Exception e) {
                        loginError.setText("❌ Lỗi hiển thị giao diện: " + e.getMessage());
                    }
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    String msg = e.getMessage();
                    if (msg != null && msg.contains("MAINTENANCE:")) {
                        String endTime = msg.substring(msg.indexOf("MAINTENANCE:") + "MAINTENANCE:".length());
                        loginError.setText("❌ Hệ thống hiện đang được bảo trì.\n" +
                                           "Hoàn tất: " + endTime);
                        
                        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
                        alert.setTitle("Hệ thống bảo trì");
                        alert.setHeaderText("Hệ thống đang bảo trì");
                        alert.setContentText("Hệ thống hiện đang được bảo trì để nâng cấp và cải thiện dịch vụ.\n" +
                                           "Thời gian dự kiến hoàn tất: " + endTime + ".\n" +
                                           "Vui lòng quay lại sau. Xin cảm ơn!");
                        alert.getDialogPane().setStyle("-fx-font-family: 'Inter', 'Segoe UI', sans-serif;");
                        alert.show();
                    } else {
                        loginError.setText("❌ Lỗi đăng nhập: " + e.getMessage());
                    }
                    e.printStackTrace();
                });
            }
        }).start();
    }

    // ---- Register Handler ----
    @FXML
    private void handleRegister() {
        String name     = regName.getText().trim();
        String email    = regEmail.getText().trim();
        String password = regPassword.getText();
        String role     = mapRole(regRoleCombo.getValue());

        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || role == null) {
            regError.setText("⚠ Vui lòng điền đầy đủ thông tin.");
            return;
        }
        if (!isValidEmail(email)) {
            regError.setText("⚠ Email không đúng định dạng.");
            return;
        }
        if (password.length() < 8) {
            regError.setText("⚠ Mật khẩu phải ít nhất 8 ký tự.");
            return;
        }

        regError.setText("Đang đăng ký...");

        new Thread(() -> {
            try {
                boolean ok = ServiceProvider.getUserService().register(name, email, password, role);
                javafx.application.Platform.runLater(() -> {
                    if (ok) {
                        regError.setStyle("-fx-text-fill: #2E7D32;");
                        regError.setText("✅ Đăng ký thành công! Hãy đăng nhập.");
                        // Clear form
                        regName.clear();
                        regEmail.clear();
                        regPassword.clear();
                        // Switch back to login after 1.2s
                        new Thread(() -> {
                            try { Thread.sleep(1200); } catch (InterruptedException ignored) {}
                            javafx.application.Platform.runLater(this::switchToLogin);
                        }).start();
                    } else {
                        regError.setText("❌ Email đã được sử dụng.");
                    }
                });
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    regError.setText("❌ Lỗi: " + e.getMessage());
                    e.printStackTrace();
                });
            }
        }).start();
    }
    private String mapRole(String displayRole) {
        if (displayRole == null) return "BIDDER";
        return switch (displayRole) {
            case "Admin" -> "ADMIN";
            default -> "BIDDER";
        };
    }

    private boolean isValidEmail(String email) {
        String emailRegex = "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";
        return email.matches(emailRegex);
    }
}

