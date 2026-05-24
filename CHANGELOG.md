# CHANGELOG — eCom Project

Mọi thay đổi quan trọng sẽ được ghi lại ở đây. Format: ngày, file sửa, nội dung thay đổi, lý do.

---

## [2026-05-24] Fix label text trắng không nhìn thấy

### Files sửa:
- `client/.../Styles/style.css`

### Thay đổi:

| # | Vị trí | Thay đổi | Lý do |
|---|--------|---------|-------|
| 1 | `.root` | Thêm `-fx-text-fill: #0F172A` | Đảm bảo text-fill mặc định luôn dark trên nền xám nhạt |
| 2 | Thêm rule `.label` | `-fx-text-fill: #0F172A` | Label không có styleClass cụ thể bị kế thừa text-fill trắng từ container/sidebar → không nhìn thấy trên card trắng |

---

## [2026-05-24] Thêm ScrollPane cho AuctionDetail và CreateAuction

### Files sửa:
- `client/.../Fxml/Client/Bidder/AuctionDetail.fxml`
- `client/.../Fxml/Client/Seller/CreateAuctionController.fxml`

### Thay đổi:

| # | File | Thay đổi | Lý do |
|---|------|---------|-------|
| 1 | `AuctionDetail.fxml` | Bọc cột trái (Thông tin + Đặt giá + Auto-Bid) trong `<ScrollPane fitToWidth="true" fitToHeight="false">` | Cửa sổ nhỏ không scroll được → không thấy phần Auto-Bid ở dưới. Dùng `fitToHeight="false"` để nội dung dài tự nhiên, không bị "bóp méo" |
| 2 | `CreateAuctionController.fxml` | Bọc toàn bộ VBox gốc trong `<ScrollPane fitToWidth="true" fitToHeight="false">` | Màn hình nhỏ không thấy nút "Đăng phiên đấu giá" ở dưới cùng |

### Lưu ý kỹ thuật:
- `fitToHeight="false"` là chìa khoá: nếu dùng `true`, JavaFX ép nội dung co lại bằng viewport → text bị ẩn/ biến mất
- Background transparent cho ScrollPane để không che theme

---

## [2026-05-24] Fix đấu giá bị chặn sau vài lần đặt

### Files sửa:
- `client/.../bidder/AuctionDetailController.java`

### Thay đổi:

| # | Vị trí | Trước | Sau | Lý do |
|---|--------|-------|-----|-------|
| 1 | `populateAuctionInfo()` | Chỉ check `status.equals("ACTIVE")` | Check cả `"ACTIVE"` lẫn `"RUNNING"` | Server chấp nhận cả 2 status, nhưng client chỉ cho phép "ACTIVE" → nút đặt giá bị disable nhầm khi auction có status "RUNNING" |
| 2 | `onPlaceBid()` — sau bid thành công | Không cập nhật `currentPrice` | Cập nhật `currentPrice` từ `response.getData().amount` + cập nhật label | Nếu broadcast chưa kịp đến, lần bid tiếp client vẫn dùng giá cũ → validation sai ("giá đặt phải cao hơn giá hiện tại") |
| 3 | `onPlaceBid()` — safety timeout | Không có | Thêm thread re-enable `btnPlaceBid` sau 10s | Nếu socket timeout hoặc exception không bắt được, nút bị kẹt disable vĩnh viễn |

---

## [2026-05-23] Fix encoding tiếng Việt trong FXML

### Files sửa:
- `client/.../Fxml/Client/Bidder/BrowseProductsController.fxml`
- `client/.../Fxml/Client/BrowseProducts.fxml`

### Thay đổi:
- `"Phiên d?u giá dang di?n ra"` → `"Phiên đấu giá đang diễn ra"`

### Lý do:
File bị save với encoding sai (không phải UTF-8), dấu tiếng Việt bị hỏng hiển thị "?" trên UI.

---

## [2026-05-23] Cập nhật giao diện — Professional Theme

### Files sửa:
- `client/.../Styles/style.css` (toàn bộ — 475 dòng)
- 11 file `.fxml` (inline colors)

### Thay đổi chính:

| Thành phần | Trước (Theme cũ) | Sau (Theme mới) | Lý do |
|-----------|-------------------|-----------------|-------|
| Background | `#FFE2D1` (hồng đào) | `#F1F5F9` (xám nhạt) | Chuyên nghiệp hơn, giống Tailwind CSS |
| Sidebar | `#E1F0C4` (xanh lá nhạt) | `#0F172A` (dark navy) | Dark sidebar là pattern phổ biến trong dashboard |
| Primary button | `#E1F0C4` (xanh lá) | `#2563EB` (xanh dương) | Blue primary là màu standard trong UI design |
| Accent/bid | `#008a00` | `#059669` (emerald) | Tông green hiện đại hơn |
| Badge | Góc vuông, padding lớn | Bo tròn pill shape (`border-radius: 20`) | Modern badge style |
| Table header | `#E1F0C4` | `#F8FAFC` | Tinh tế, không gây chú ý quá mức |
| Scrollbar | Default | Custom thumb `#CBD5E1` | Thống nhất style |
| Dropdown/tooltip | Default | Custom style + shadow | Nhất quán UI |

### 11 FXML được cập nhật:
`BidderView.fxml`, `Client.fxml`, `Admin.fxml`, `SellerView.fxml`, `BidHistoryController.fxml`, `BidHistoryChart.fxml`, `CheckoutController.fxml`, `AuctionDetail.fxml`, `CreateAuctionController.fxml`, `MyListingsController.fxml`, `OrderManagementController.fxml`

---

## [2026-05-22] Sửa 2 file ecom.db trùng lặp + Git cleanup

### Files sửa:
- `server/.../database/DatabaseManager.java`
- `.gitignore`

### Thay đổi:

| # | File | Trước | Sau | Lý do |
|---|------|-------|-----|-------|
| 1 | `DatabaseManager.java` dòng 15 | `jdbc:sqlite:ecom.db` | `jdbc:sqlite:server/ecom.db` | Đường dẫn tương đối → SQLite tạo file DB tại CWD. Chạy từ root tạo `ecom.db`, chạy từ `server/` tạo `server/ecom.db` → 2 file trùng lặp |
| 2 | `.gitignore` | Không có rule cho `*.db` | Thêm `*.db` | Database file không nên commit vào git |
| 3 | Git tracking | `ecom.db` và `server/ecom.db` bị track | `git rm --cached` cả 2 | Gỡ file database khỏi git index |

### Hành động khác:
- Xóa file `ecom.db` thừa ở root (file đã được tạo nhầm)
- Giữ lại `server/ecom.db` trên ổ đĩa (file chính)

---

## [2026-05-22] Tạo batch scripts chạy project

### Files tạo/sửa:
- `run-client.bat` (tạo mới)
- `run-server.bat` (cập nhật)

### Thay đổi:

| File | Trước | Sau | Lý do |
|------|-------|-----|-------|
| `run-server.bat` | Classpath thủ công liệt kê từng `.jar` | `mvnw.cmd -pl server exec:java` | Maven tự resolve dependencies, không cần hardcode path |
| `run-client.bat` | Không có | `mvnw.cmd -pl client javafx:run` | Tạo mới để dễ chạy client bằng double-click |

### Lưu ý:
- Cả 2 file đều set `JAVA_HOME=C:\Program Files\Java\jdk-25.0.2` (hardcode cho máy dev hiện tại)
- Luôn chạy Server trước, Client sau