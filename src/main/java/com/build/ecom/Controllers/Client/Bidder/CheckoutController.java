package com.build.ecom.Controllers.Client.Bidder;

import com.build.ecom.server.DatabaseManager;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class CheckoutController {

    @FXML private Label lblProductName;
    @FXML private Label lblFinalPrice;
    @FXML private TextField txtAddress;
    @FXML private TextField txtPhone;
    @FXML private TextArea txtNote;
    @FXML private Button btnConfirm;
    @FXML private Button btnCancel;

    private int productId;
    private String buyerUsername;
    private String sellerUsername;
    private double finalPrice;
    private String productName;

    public void initData(int productId, String productName, String buyer, String seller, double price) {
        this.productId      = productId;
        this.productName    = productName;
        this.buyerUsername  = buyer;
        this.sellerUsername = seller;
        this.finalPrice     = price;

        lblProductName.setText("Sản phẩm: " + productName);
        lblFinalPrice.setText(String.format("Giá thanh toán: %,.0f VNĐ", price));
    }

    @FXML
    public void onConfirmOrder() {
        String address = txtAddress.getText().trim();
        String phone   = txtPhone.getText().trim();
        String note    = txtNote.getText().trim();

        if (address.isEmpty() || phone.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Thiếu thông tin",
                    "Vui lòng điền đầy đủ địa chỉ và số điện thoại.");
            return;
        }

        boolean success = DatabaseManager.createOrder(
                productId, buyerUsername, sellerUsername, finalPrice, address, phone, note);

        if (success) {
            showAlert(Alert.AlertType.INFORMATION, "Đặt hàng thành công",
                    "Đơn hàng của bạn đã được ghi nhận!\nChúng tôi sẽ liên hệ sớm nhất.");
            closeWindow();
        } else {
            showAlert(Alert.AlertType.ERROR, "Lỗi", "Không thể tạo đơn hàng. Vui lòng thử lại.");
        }
    }

    @FXML
    public void onCancel() {
        closeWindow();
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void closeWindow() {
        Stage stage = (Stage) btnConfirm.getScene().getWindow();
        stage.close();
    }
}
