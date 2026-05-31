# eCom - Hệ thống Đấu giá Trực tuyến

## 1. Mô tả

**eCom** là ứng dụng desktop mô phỏng sàn thương mại điện tử cho phép người dùng đăng ký, đăng nhập, tạo phiên đấu giá, đặt giá và quản lý giao dịch theo thời gian thực. Hệ thống hoạt động theo kiến trúc **Client-Server** qua Socket, với giao diện người dùng xây dựng bằng JavaFX.

### Phạm vi hệ thống:
- **Người bán (Seller):** Tạo và quản lý phiên đấu giá, theo dõi doanh thu
- **Người mua (Bidder):** Duyệt sản phẩm, đặt giá, xem lịch sử đấu giá, quản lý ví tiền
- **Quản trị viên (Admin):** Quản lý người dùng, sản phẩm, xem thống kê hệ thống

---

## 2. Công nghệ sử dụng

| Thành phần | Công nghệ |
|------------|-----------|
| **Ngôn ngữ** | Java 21 |
| **Giao diện** | JavaFX 21.0.6 (FXML + CSS) |
| **Kết nối mạng** | Java Socket (TCP) |
| **Cơ sở dữ liệu** | SQLite (via sqlite-jdbc 3.45.1.0) |
| **Build tool** | Maven 3.8.5 (Maven Wrapper) |
| **Thư viện UI** | ControlsFX 11.2.1, Ikonli 12.3.1 |
| **Testing** | JUnit 5.12.1 |

### Yêu cầu cài đặt:
- **Java Development Kit (JDK) 21** hoặc cao hơn
- Không cần cài đặt Maven riêng (sử dụng Maven Wrapper có sẵn)

---

## 3. Cấu trúc thư mục

```
eCom/
├── run.bat                    # Chạy cả Server + Client
├── run-server.bat             # Chạy Server riêng
├── run-client.bat             # Chạy Client riêng
├── mvnw.cmd                   # Maven Wrapper (Windows)
├── pom.xml                    # Cấu hình Maven
├── ecom.db                    # SQLite database
│
├── src/main/java/com/build/ecom/
│   ├── App.java               # Entry point (launcher)
│   ├── Launcher.java          # JavaFX launcher
│   ├── DatabaseSeeder.java    # Khởi tạo dữ liệu mẫu
│   │
│   ├── client/                # 🔹 Module Client
│   │   ├── ClientApp.java     # Main client application
│   │   └── network/           # Kết nối socket client
│   │
│   ├── server/                # 🔹 Module Server
│   │   ├── ServerApp.java     # Main server application
│   │   ├── ClientHandler.java # Xử lý kết nối client
│   │   ├── AuctionManager.java# Quản lý đấu giá
│   │   ├── database/          # Quản lý database
│   │   ├── handler/           # Request handlers
│   │   └── network/           # Kết nối socket server
│   │
│   ├── common/                # 🔹 Module dùng chung
│   │   ├── constant/          # Hằng số (ServerConstants)
│   │   └── dto/               # Data Transfer Objects
│   │
│   ├── Controllers/           # 🔹 Controllers (FXML)
│   │   ├── LoginController.java
│   │   ├── Admin/             # AdminController
│   │   └── Client/            # ClientController
│   │       ├── Seller/        # SellerController, CreateAuction, Revenue
│   │       ├── Bidder/        # BidderController, ActiveBids, Purchases, Wallet
│   │       └── Components/    # ProductCard, BrowseProduct, ProductDetail
│   │
│   ├── Models/                # 🔹 Models
│   │   ├── User.java, Admin.java, Entity.java
│   │   ├── Bidder/            # Bidder models
│   │   └── Seller/            # Auction model
│   │
│   ├── Services/              # 🔹 Services
│   │   ├── Interfaces/        # Service interfaces
│   │   ├── Local*.java        # Local mode services
│   │   ├── Socket*.java       # Socket mode services
│   │   ├── DatabaseService.java
│   │   ├── WalletService.java
│   │   └── ServiceProvider.java
│   │
│   ├── Utils/                 # 🔹 Utilities
│   │   ├── AlertUtils.java
│   │   ├── FxmlUtils.java
│   │   ├── MoneyUtils.java
│   │   └── TimeUtils.java
│   │
│   └── Views/                 # 🔹 View factory
│       └── ViewFactory.java
│
└── src/main/resources/
    ├── Fxml/                  # FXML layout files
    │   ├── Login.fxml
    │   ├── Admin/Admin.fxml
    │   └── Client/Client.fxml, ProductDetail.fxml, ...
    └── Styles/                # CSS stylesheets
        ├── style.css, login.css, admin.css
```

---

## 4. Vị trí các file JAR

Sau khi build (`mvnw.cmd clean package -DskipTests`), các file JAR được tạo tại:

```
target/eCom-1.0-SNAPSHOT-shaded.jar    # Fat JAR (~68MB, bao gồm tất cả dependencies)
target/eCom-1.0-SNAPSHOT.jar           # JAR thường (~3MB, chỉ chứa code dự án)
```

**Lưu ý:** Fat JAR không thể chạy trực tiếp với `java -jar` do JavaFX cần native modules. Sử dụng script batch hoặc `mvnw.cmd javafx:run` để chạy.

---

## 5. Hướng dẫn chạy

### ⚠️ QUAN TRỌNG: Phải chạy Server TRƯỚC, Client SAU!

### Cách 1: Chạy tất cả (Server + Client tự động)
```bash
.\run.bat
```

### Cách 2: Chạy riêng từng phần

**Bước 1 - Khởi động Server:**
```bash
.\run-server.bat
```
Server sẽ lắng nghe trên port `9999`.

**Bước 2 - Khởi động Client (trong terminal mới):**
```bash
.\run-client.bat
```

### Cách 3: Chạy qua Maven
```bash
# Compile trước
.\mvnw.cmd clean compile

# Chạy server
.\mvnw.cmd exec:java -Dexec.mainClass="com.build.ecom.server.ServerApp"

# Chạy client (terminal khác)
.\mvnw.cmd javafx:run
```

---

## 6. Danh sách chức năng đã hoàn thành

### 👤 Xác thực & Phân quyền
- [x] Đăng ký tài khoản mới
- [x] Đăng nhập / Đăng xuất
- [x] Phân quyền: Bidder, Seller, Admin
- [x] Chuyển đổi giữa các vai trò

### 🛒 Chức năng User(bidder/seller)
- [x] Tạo phiên đấu giá mới (đặt giá khởi điểm, thời gian kết thúc)
- [x] Quản lý danh sách sản phẩm (My Listings)
- [x] Xem chi tiết sản phẩm
- [x] Quản lý đơn hàng (Order Management)
- [x] Xem doanh thu (Revenue)
- [x] Duyệt danh sách sản phẩm (Browse Products)
- [x] Xem chi tiết sản phẩm
- [x] Đặt giá (Place Bid)
- [x] Đấu giá tự động (Auto Bid)
- [x] Ví tiền (Wallet) - Nạp tiền, xem số dư
- [x] Lịch sử đấu giá (Active Bids)
- [x] Danh sách mua hàng (Purchases)

### 🔧 Chức năng Admin
- [x] Dashboard tổng quan hệ thống
- [x] Quản lý tài khoản người dùng
- [x] Quản lý sản phẩm / phiên đấu giá
- [x] Xem thống kê

### 🖥️ Hệ thống Server
- [x] Xử lý kết nối Socket đa client
- [x] Request Router phân loại yêu cầu
- [x] Quản lý đấu giá tự động (AuctionManager)
- [x] Cơ sở dữ liệu SQLite
- [x] Auto Bid Handler
- [x] Wallet Handler (quản lý ví tiền)

### 🎨 Giao diện
- [x] Giao diện Login hiện đại
- [x] Layout chính với sidebar điều hướng
- [x] Product Card hiển thị sản phẩm
- [x] Responsive CSS styling
- [x] Dark/Light theme support

---

## 7. Phân chia công việc

| Thành viên | Frontend (UI) | Backend (Service) | File chính |
|------------|--------------|------------------|-----------|
| Trần Đức Kiên | Bidder Home, History, Checkout | BidService: placeBid(), kiểm tra giá | Bidder.fxml, BidderController.java |
| Nguyễn Đức Tiến | Create Auction, List, Order | ProductService, AuctionService: tạo auction, trạng thái | Seller.fxml, SellerController.java |
| Nguyễn Tiến Nam | Login, Main Layout, Chuyển role | UserService: login/register, phân quyền, Navigation | Login.fxml, Client.fxml |
| Phạm Đức Minh | Dashboard, Danh sách account, Danh sách admin | AdminService: quản lý user, thống kê | Admin.fxml, AdminController.java |

---

## 8. Thông tin Server

- **Host:** `127.0.0.1` (localhost)
- **Port:** `9999`
- **Database:** `ecom.db` (SQLite)

---

*© 2026 - Nhóm phát triển eCom*