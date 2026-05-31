# Kiến trúc Tổng thể - eCom Auction System

## 1. Sơ đồ Tổng quan Hệ thống

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                           NGƯỜI DÙNG (Users)                               │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐        │
│  │   Bidder    │  │   Seller    │  │    Admin    │  │   Guest     │        │
│  └──────┬──────┘  └──────┬──────┘  └──────┬──────┘  └──────┬──────┘        │
└─────────┼────────────────┼────────────────┼────────────────┼────────────────┘
          │                │                │                │
          ▼                ▼                ▼                ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                           CLIENT APPLICATION                                │
│                     (JavaFX Desktop - Port: Dynamic)                        │
│                                                                             │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                      PRESENTATION LAYER                              │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐              │   │
│  │  │  Login.fxml  │  │ Client.fxml  │  │  Admin.fxml  │              │   │
│  │  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘              │   │
│  │         │                 │                  │                      │   │
│  │         ▼                 ▼                  ▼                      │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐              │   │
│  │  │   Login      │  │   Client     │  │    Admin     │              │   │
│  │  │  Controller  │  │  Controller  │  │  Controller  │              │   │
│  │  └──────────────┘  └──────────────┘  └──────────────┘              │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                    │                                        │
│                                    ▼                                        │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                      BUSINESS LOGIC LAYER                           │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐              │   │
│  │  │  UserService │  │ ProductService│  │  BidService  │              │   │
│  │  └──────────────┘  └──────────────┘  └──────────────┘              │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐              │   │
│  │  │ WalletService│  │AuctionService│  │ AdminService │              │   │
│  │  └──────────────┘  └──────────────┘  └──────────────┘              │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                    │                                        │
│                                    ▼                                        │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                      NETWORK LAYER (Socket)                         │   │
│  │  ┌─────────────────────────────────────────────────────────────┐   │   │
│  │  │                    ClientNetwork                             │   │   │
│  │  │  ┌─────────┐  ┌─────────────────┐  ┌─────────────────┐    │   │   │
│  │  │  │ Socket  │  │ Request/Response│  │  Serializer     │    │   │   │
│  │  │  │Connection│  │    Handler      │  │  (JSON)         │    │   │   │
│  │  │  └─────────┘  └─────────────────┘  └─────────────────┘    │   │   │
│  │  └─────────────────────────────────────────────────────────────┘   │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────────────┘
                                    │
                                    │ TCP Socket (Port 9999)
                                    │ JSON Request/Response
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                            SERVER APPLICATION                               │
│                      (Standalone - Port: 9999)                              │
│                                                                             │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                      NETWORK LAYER                                  │   │
│  │  ┌─────────────────────────────────────────────────────────────┐   │   │
│  │  │                    ServerSocket                              │   │   │
│  │  │  ┌─────────┐  ┌─────────────────┐  ┌─────────────────┐    │   │   │
│  │  │  │ Acceptor │  │ ClientHandler   │  │  RequestRouter  │    │   │   │
│  │  │  │ Thread   │  │ (per client)    │  │                 │    │   │   │
│  │  │  └─────────┘  └─────────────────┘  └─────────────────┘    │   │   │
│  │  └─────────────────────────────────────────────────────────────┘   │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                    │                                        │
│                                    ▼                                        │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                      REQUEST HANDLERS                               │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐              │   │
│  │  │    User      │  │   Product    │  │     Bid      │              │   │
│  │  │   Handler    │  │   Handler    │  │   Handler    │              │   │
│  │  └──────────────┘  └──────────────┘  └──────────────┘              │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐              │   │
│  │  │   Wallet     │  │   Auction    │  │   AutoBid    │              │   │
│  │  │   Handler    │  │   Handler    │  │   Handler    │              │   │
│  │  └──────────────┘  └──────────────┘  └──────────────┘              │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                    │                                        │
│                                    ▼                                        │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                      BUSINESS LOGIC LAYER                           │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐              │   │
│  │  │AuctionManager│  │  BidService  │  │ ProductService│              │   │
│  │  │ (Scheduler)  │  │              │  │               │              │   │
│  │  └──────────────┘  └──────────────┘  └──────────────┘              │   │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐              │   │
│  │  │WalletService │  │ UserService  │  │ AdminService │              │   │
│  │  └──────────────┘  └──────────────┘  └──────────────┘              │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
│                                    │                                        │
│                                    ▼                                        │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │                      DATA ACCESS LAYER                              │   │
│  │  ┌─────────────────────────────────────────────────────────────┐   │   │
│  │  │                  DatabaseManager                            │   │   │
│  │  │  ┌─────────────────────────────────────────────────────┐   │   │   │
│  │  │  │              SQLite Database (ecom.db)               │   │   │   │
│  │  │  │  ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐   │   │   │   │
│  │  │  │  │ Users   │ │ Products│ │  Bids   │ │ Wallets │   │   │   │   │
│  │  │  │  └─────────┘ └─────────┘ └─────────┘ └─────────┘   │   │   │   │
│  │  │  └─────────────────────────────────────────────────────┘   │   │   │
│  │  └─────────────────────────────────────────────────────────────┘   │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────────────┘
                                    │
                                    │ File I/O
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                           SQLITE DATABASE                                   │
│                              ecom.db                                        │
│  ┌─────────────────────────────────────────────────────────────────────┐   │
│  │  Tables:                                                            │   │
│  │  • users (id, username, password, role, balance)                   │   │
│  │  • products (id, name, description, seller_id, status)             │   │
│  │  • auctions (id, product_id, start_price, current_price,          │   │
│  │              start_time, end_time, status)                         │   │
│  │  • bids (id, auction_id, bidder_id, amount, timestamp)            │   │
│  │  • wallets (id, user_id, balance, transactions)                   │   │
│  └─────────────────────────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────────────┘
```

## 2. Luồng Dữ liệu (Data Flow)

```
┌─────────┐    JSON Request    ┌─────────┐    SQL Query    ┌─────────┐
│ Client  │ ──────────────────►│ Server  │ ───────────────►│ SQLite  │
│ (GUI)   │ ◄──────────────────│ (Logic) │ ◄───────────────│  (DB)   │
└─────────┘   JSON Response    └─────────┘   Result Set    └─────────┘

Luồng chi tiết:
1. User thao tác trên GUI → Controller nhận event
2. Controller gọi Service → Service tạo Request object
3. Request được serialize thành JSON → gửi qua Socket
4. Server nhận Request → RequestRouter phân loại
5. Handler xử lý → gọi Service → truy vấn Database
6. Response trả về → serialize JSON → gửi về Client
7. Client deserialize → cập nhật GUI
```

## 3. Kiến trúc Module

```
com.build.ecom/
├── client/                           # CLIENT MODULE
│   ├── ClientApp.java               # Entry point
│   └── network/                     # Socket communication
│
├── server/                           # SERVER MODULE
│   ├── ServerApp.java               # Entry point
│   ├── ClientHandler.java           # Per-client thread
│   ├── AuctionManager.java          # Scheduled tasks
│   ├── database/                    # DB access
│   ├── handler/                     # Request handlers
│   └── network/                     # Server socket
│
├── common/                           # SHARED MODULE
│   ├── constant/                    # Constants
│   └── dto/                         # Data Transfer Objects
│
├── Controllers/                      # PRESENTATION LAYER
│   ├── LoginController.java
│   ├── Admin/AdminController.java
│   └── Client/
│       ├── ClientController.java
│       ├── Seller/
│       ├── Bidder/
│       └── Components/
│
├── Models/                           # DOMAIN MODELS
│   ├── User.java
│   ├── Entity.java
│   ├── Bidder/
│   └── Seller/
│
├── Services/                         # BUSINESS SERVICES
│   ├── Interfaces/                  # Service contracts
│   ├── Local*.java                  # Local implementations
│   ├── Socket*.java                 # Remote implementations
│   └── ServiceProvider.java         # Factory
│
├── Utils/                            # UTILITIES
│   ├── AlertUtils.java
│   ├── FxmlUtils.java
│   ├── MoneyUtils.java
│   └── TimeUtils.java
│
└── Views/                            # VIEW FACTORY
    └── ViewFactory.java
```

## 4. Kiến trúc Triển khai (Deployment)

```
                    ┌─────────────────────────────────────┐
                    │        DEVELOPMENT ENVIRONMENT       │
                    │         (Single Machine)             │
                    └─────────────────────────────────────┘
                                      │
                    ┌─────────────────┴─────────────────┐
                    │                                     │
                    ▼                                     ▼
    ┌───────────────────────────┐     ┌───────────────────────────┐
    │      SERVER PROCESS       │     │      CLIENT PROCESS       │
    │                           │     │                           │
    │  run-server.bat           │     │  run-client.bat           │
    │  ┌─────────────────────┐ │     │  ┌─────────────────────┐ │
    │  │  JVM Process        │ │     │  │  JVM Process        │ │
    │  │  ┌───────────────┐  │ │     │  │  ┌───────────────┐  │ │
    │  │  │ ServerApp     │  │ │     │  │  │ ClientApp     │  │ │
    │  │  │ Port: 9999    │  │ │     │  │  │ (JavaFX GUI)  │  │ │
    │  │  └───────────────┘  │ │     │  │  └───────────────┘  │ │
    │  └─────────────────────┘ │     │  └─────────────────────┘ │
    └───────────────────────────┘     └───────────────────────────┘
                    │                                     │
                    │         TCP Socket (9999)           │
                    └─────────────────────────────────────┘
                                      │
                                      ▼
                    ┌─────────────────────────────────────┐
                    │         SHARED RESOURCES             │
                    │  • ecom.db (SQLite)                  │
                    │  • Configuration files               │
                    └─────────────────────────────────────┘
```

## 5. Patterns Sử dụng

| Pattern | Vị trí | Mô tả |
|---------|--------|-------|
| **MVC** | Controllers + Models + Views | Tách biệt logic, dữ liệu, giao diện |
| **Repository** | Services/Interfaces | Abstract data access |
| **Factory** | ServiceProvider, ViewFactory | Tạo đối tượng linh hoạt |
| **Observer** | AuctionManager | Thông báo thay đổi giá |
| **Command** | Request/Response | Đóng gói yêu cầu |
| **Strategy** | Local/Socket Services | Hoán đổi cách implement |
| **Singleton** | DatabaseManager, SessionService | Instance duy nhất |
| **Thread-per-Client** | ClientHandler | Mỗi client một thread |

## 6. Giao thức Truyền thông (Protocol)

```
REQUEST FORMAT:
{
    "type": "BID_PLACE",
    "data": {
        "auctionId": 123,
        "amount": 150.00,
        "bidderId": 45
    },
    "timestamp": "2026-05-31T22:30:00Z"
}

RESPONSE FORMAT:
{
    "status": "SUCCESS",
    "data": {
        "bidId": 789,
        "newPrice": 150.00,
        "message": "Bid placed successfully"
    },
    "error": null
}

REQUEST TYPES:
• USER_LOGIN, USER_REGISTER, USER_LOGOUT
• PRODUCT_LIST, PRODUCT_DETAIL, PRODUCT_CREATE
• AUCTION_CREATE, AUCTION_LIST, AUCTION_DETAIL
• BID_PLACE, BID_HISTORY, BID_AUTO
• WALLET_BALANCE, WALLET_DEPOSIT, WALLET_WITHDRAW
• ADMIN_USERS, ADMIN_PRODUCTS, ADMIN_STATS
```

## 7. Công nghệ Sử dụng

| Layer | Technology | Version |
|-------|-----------|---------|
| **GUI** | JavaFX | 21.0.6 |
| **Language** | Java | 21 |
| **Network** | Java Socket | Built-in |
| **Serialization** | Jackson JSON | 2.17.0 |
| **Database** | SQLite | 3.45.1.0 |
| **Build** | Maven | 3.8.5 |
| **UI Controls** | ControlsFX | 11.2.1 |
| **Icons** | Ikonli | 12.3.1 |