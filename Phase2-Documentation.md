# Phase 2: Exceptions & Unit Tests — Tài liệu giải thích

## 📋 Tổng quan

Phase 2 tập trung vào **nâng cao chất lượng code** cho hệ thống đấu giá online (eCom), bao gồm:
1. Custom Exceptions — xử lý lỗi nghiệp vụ rõ ràng
2. Unit Tests (JUnit 5) — kiểm tra logic tự động
3. CI/CD (GitHub Actions) — tự động chạy test khi push code

---

## 1. Custom Exceptions

### 1.1 Tại sao cần Custom Exceptions?

Trong Phase 1, khi có lỗi nghiệp vụ (ví dụ: bid giá quá thấp), code trả về `Response.error("message")` với String thuần. Điều này có vấn đề:

```java
// ❌ CÁCH CŨ: Dùng String để phân biệt lỗi
if (!rs.next()) {
    conn.rollback();
    return Response.error("Auction not found");  // Caller không biết đây là lỗi gì
}
```

**Vấn đề:**
- Caller không thể phân biệt loại lỗi (not found? closed? invalid bid?)
- Không thể catch từng loại lỗi riêng biệt
- Khó viết unit test chính xác
- Vi phạm nguyên tắc **Exception Handling Best Practice**

**Giải pháp:** Tạo 3 custom exception classes:

```
server/src/main/java/com/build/ecom/server/exception/
├── InvalidBidException.java      ← Bid giá thấp hơn minimum
├── AuctionClosedException.java   ← Auction đã đóng/không active
└── AuctionNotFoundException.java ← Auction không tồn tại trong DB
```

### 1.2 Cấu trúc từng Exception

```java
// InvalidBidException.java
package com.build.ecom.server.exception;

public class InvalidBidException extends Exception {
    public InvalidBidException(String message) { super(message); }
}
```

**Tại sao extends `Exception` (checked) mà không phải `RuntimeException` (unchecked)?**

- **Checked exception** bắt buộc caller phải xử lý (try-catch hoặc throws)
- Phù hợp với lỗi nghiệp vụ **có thể xảy ra và nên được xử lý** (ví dụ: người dùng nhập giá sai)
- RuntimeException thường dùng cho lỗi lập trình (NullPointerException, ClassCastException)

### 1.3 Cách sử dụng trong BidHandler

```java
// ✅ CÁCH MỚI: Dùng Custom Exceptions
try {
    // 1. Kiểm tra auction tồn tại
    if (!rs.next()) {
        conn.rollback();
        throw new AuctionNotFoundException("Auction #" + auctionId + " not found");
    }

    // 2. Kiểm tra auction còn active
    if (!"ACTIVE".equals(status)) {
        conn.rollback();
        throw new AuctionClosedException("Auction #" + auctionId + " is not active (status: " + status + ")");
    }

    // 3. Kiểm tra giá hợp lệ
    double minBid = currentPrice + Math.max(minIncrement, 1);
    if (amount < minBid) {
        conn.rollback();
        throw new InvalidBidException("Bid amount " + amount + " is below minimum " + minBid);
    }

    // ... logic đặt bid ...

} catch (AuctionNotFoundException | AuctionClosedException | InvalidBidException e) {
    // Bắt từng loại exception → trả về error message tương ứng
    return Response.error(e.getMessage());
} catch (SQLException e) {
    return Response.error("Database error: " + e.getMessage());
}
```

**Lợi ích:**
- Code đọc dễ hiểu hơn — biết chính xác lỗi gì xảy ra
- Dễ mở rộng: muốn thêm exception mới (ví dụ: `BidderBannedException`) chỉ cần tạo class mới
- Unit test có thể verify chính xác exception type được throw

---

## 2. Unit Tests (JUnit 5)

### 2.1 Tại sao cần Unit Tests?

Unit tests giúp:
- **Phát hiện bug sớm** — biết ngay code có lỗi sau mỗi lần thay đổi
- **Tự tin refactor** — sửa code mà không sợ phá functionality cũ
- **Tài liệu sống** — đọc test case để hiểu code hoạt động thế nào
- **Bắt buộc cho CI/CD** — GitHub Actions sẽ tự động chạy test khi push

### 2.2 BidHandlerTest.java — 6 test cases

File: `server/src/test/java/com/build/ecom/server/handler/BidHandlerTest.java`

#### Test 1: `testPlaceBid_Success` — Bid thành công

```java
@Test
@DisplayName("Place bid thành công khi giá hợp lệ")
void testPlaceBid_Success() throws Exception {
    ClientSession session = createMockSession();
    Request request = createBidRequest(testAuctionId, testBidderId, 120.0);

    Response response = bidHandler.placeBid(request, session);

    assertTrue(response.isSuccess(), "Bid should succeed");
    assertEquals("Bid placed successfully", response.getMessage());
}
```

**Mục đích:** Verify flow bình thường — khi mọi thứ hợp lệ, bid phải thành công và trả về data đúng.

#### Test 2: `testPlaceBid_BelowMinimum` — Bid giá thấp

```java
@Test
@DisplayName("Từ chối bid khi giá thấp hơn minimum (InvalidBidException)")
void testPlaceBid_BelowMinimum() throws Exception {
    // Giá hiện tại = 120, min_increment = 10 → minimum = 130
    Request request = createBidRequest(testAuctionId, testBidderId, 125.0); // < 130

    Response response = bidHandler.placeBid(request, session);

    assertFalse(response.isSuccess());
    assertTrue(response.getMessage().contains("below minimum"));
}
```

**Mục đích:** Verify `InvalidBidException` được throw khi bid amount < current_price + min_increment.

#### Test 3: `testPlaceBid_AuctionNotFound` — Auction không tồn tại

```java
@Test
@DisplayName("Từ chối bid khi auction không tồn tại (AuctionNotFoundException)")
void testPlaceBid_AuctionNotFound() throws Exception {
    Request request = createBidRequest(999999, testBidderId, 100.0); // ID không tồn tại

    Response response = bidHandler.placeBid(request, session);

    assertFalse(response.isSuccess());
    assertTrue(response.getMessage().contains("not found"));
}
```

**Mục đích:** Verify `AuctionNotFoundException` khi auction ID không có trong database.

#### Test 4: `testPlaceBid_AuctionClosed` — Auction đã đóng

```java
@Test
@DisplayName("Từ chối bid khi auction đã đóng (AuctionClosedException)")
void testPlaceBid_AuctionClosed() throws Exception {
    // Tạo auction với status = CLOSED
    // ...
    Response response = bidHandler.placeBid(request, session);

    assertFalse(response.isSuccess());
    assertTrue(response.getMessage().contains("not active"));
}
```

**Mục đích:** Verify `AuctionClosedException` khi auction status != "ACTIVE".

#### Test 5: `testPlaceBid_ConcurrentBidding` — Concurrent bidding

```java
@Test
@DisplayName("Concurrent bidding không bị race condition")
void testPlaceBid_ConcurrentBidding() throws Exception {
    // Pre-create 5 mock sessions
    ClientSession[] sessions = new ClientSession[threadCount];
    for (int i = 0; i < threadCount; i++) {
        sessions[i] = createMockSession();
    }

    // Dùng 1 shared BidHandler instance → share ReentrantLock
    final BidHandler sharedHandler = new BidHandler();

    // 5 threads cùng bid đồng thời với ExecutorService
    // → Verify: tất cả đều thành công, bid_count = 5, current_price = 560 (cao nhất)
}
```

**Mục đích:** Kiểm tra **thread-safety** — nhiều bidder cùng bid không bị race condition.
- `ReentrantLock` per auction serialize access
- SQLite `PRAGMA busy_timeout=5000` giúp chờ khi DB bị lock
- Pre-create sessions tránh socket timing issues

#### Test 6: `testPlaceBid_ExactMinimum` — Bid đúng bằng minimum

```java
@Test
@DisplayName("Bid đúng bằng minimum price được chấp nhận")
void testPlaceBid_ExactMinimum() throws Exception {
    double minBid = currentPrice + 10; // min_increment = 10
    Request request = createBidRequest(testAuctionId, testBidderId, minBid);

    Response response = bidHandler.placeBid(request, session);

    assertTrue(response.isSuccess());
}
```

**Mục đích:** Verify edge case — bid đúng bằng minimum (không phải trên, không phải dưới) phải được chấp nhận.

### 2.3 UserHandlerTest.java — 10 test cases

File: `server/src/test/java/com/build/ecom/server/handler/UserHandlerTest.java`

| # | Test | Mục đích |
|---|------|----------|
| 1 | `testLogin_Success` | Login đúng email/password/role → thành công, session được cập nhật |
| 2 | `testLogin_WrongPassword` | Sai password → thất bại, session không thay đổi |
| 3 | `testLogin_WrongEmail` | Email không tồn tại → thất bại |
| 4 | `testLogin_MissingFields` | Thiếu email/password/role → thất bại |
| 5 | `testLogin_WrongRole` | User là BIDDER nhưng login với role SELLER → thất bại |
| 6 | `testRegister_Success` | Register với thông tin hợp lệ → thành công |
| 7 | `testRegister_DuplicateEmail` | Email đã tồn tại → "Email already exists" |
| 8 | `testRegister_ShortPassword` | Password < 6 ký tự → "Password must be at least 6 characters" |
| 9 | `testRegister_MissingFields` | Thiếu name/email/password/role → thất bại |
| 10 | `testLogin_CaseInsensitiveRole` | Login với "bidder" (lowercase) → thành công (handler convert to uppercase) |

### 2.4 Kỹ thuật test đã sử dụng

#### Mock Session qua Socket Pair

```java
private ClientSession createMockSession() throws Exception {
    int port = serverSocket.getLocalPort();
    Socket clientSocket = new Socket("localhost", port);
    Socket serverSideSocket = serverSocket.accept();
    ClientSession session = new ClientSession("test-client", serverSideSocket);
    clientSocket.close();
    return session;
}
```

**Lý do:** `ClientSession` yêu cầu Socket thật trong constructor. Không thể mock trực tiếp (không dùng Mockito). Giải pháp: tạo socket pair thật nhưng đóng client side ngay, chỉ giữ server side cho session.

#### Test Data Setup/Teardown

```java
@BeforeAll
static void setUpClass() throws Exception {
    DatabaseManager.initialize();
    // Tạo test user, product, auction trong DB
}

@AfterAll
static void tearDown() throws Exception {
    // Xóa sạch test data: bids, auctions, products, users
}
```

**Lý do:** Tests phải độc lập — không phụ thuộc vào data có sẵn trong DB. Setup tạo data cần thiết, Teardown dọn dẹp sau khi xong.

#### `@TestMethodOrder(MethodOrderer.OrderAnnotation.class)`

**Lý do:** BidHandlerTest cần chạy theo thứ tự vì:
- Test 1 (Success) tạo bid → cập nhật current_price lên 120
- Test 2 (BelowMinimum) dựa vào current_price = 120 để test bid 125 < 130
- Test 6 (ExactMinimum) dựa vào current_price mới nhất

---

## 3. Bug Fixes quan trọng

### 3.1 Fix: SQLite không hỗ trợ `FOR UPDATE`

**Vấn đề:** Code gốc dùng `SELECT ... FOR UPDATE` nhưng SQLite không hỗ trợ cú pháp này.

```java
// ❌ TRƯỚC: SQLite sẽ báo lỗi "near 'FOR': syntax error"
PreparedStatement ps = conn.prepareStatement(
    "SELECT current_price, min_increment, end_time, status FROM auctions WHERE id=? FOR UPDATE"
);

// ✅ SAU: Chỉ SELECT, ReentrantLock đã đảm bảo an toàn
PreparedStatement ps = conn.prepareStatement(
    "SELECT current_price, min_increment, end_time, status FROM auctions WHERE id=?"
);
```

**Giải thích:** `FOR UPDATE` là cú pháp của PostgreSQL/MySQL để lock row khi đọc. SQLite không hỗ trợ. Tuy nhiên, vì đã có `ReentrantLock` per auction serialize access, `FOR UPDATE` không cần thiết.

### 3.2 Fix: Thêm `PRAGMA busy_timeout`

```java
// ❌ TRƯỚC: busy_timeout = 0 (default) → SQLite trả lỗi "database is locked" ngay lập tức
// ✅ SAU:
st.execute("PRAGMA busy_timeout=5000;"); // Chờ tối đa 5s khi DB bị lock
```

**Giải thích:** Khi nhiều thread cùng ghi vào SQLite:
1. Thread A mở connection, bắt đầu ghi
2. Thread B mở connection, cố gắng ghi → SQLite báo "database is locked"
3. Với `busy_timeout=5000`, SQLite sẽ **chờ 5 giây** rồi thử lại thay vì fail ngay

### 3.3 Fix: Thêm `maven-surefire-plugin`

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <version>3.2.5</version>
</plugin>
```

**Giải thích:** Maven Surefire Plugin chịu trách nhiệm chạy unit tests. Version 3.2.5 hỗ trợ JUnit 5 (JUnit Platform). Nếu không có plugin này, Maven sẽ không nhận diện JUnit 5 tests.

---

## 4. CI/CD — GitHub Actions

### 4.1 File: `.github/workflows/maven.yml`

```yaml
name: Java CI with Maven

on:
  push:
    branches: [ "main", "master", "develop" ]
  pull_request:
    branches: [ "main", "master", "develop" ]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
      - run: mvn -B clean compile
      - run: mvn -B test
```

**Tác dụng:**
- Mỗi lần push code lên GitHub → tự động chạy `mvn test`
- Nếu test fail → hiển thị đỏ (❌) trên GitHub, cảnh báo developer
- Nếu test pass → hiển thị xanh (✅), code sẵn sàng merge
- Upload test reports làm artifact để review sau

---

## 5. Cấu trúc file mới trong Phase 2

```
eCom/
├── .github/
│   └── workflows/
│       └── maven.yml                          ← CI/CD workflow
├── server/
│   ├── src/
│   │   ├── main/java/.../
│   │   │   ├── exception/
│   │   │   │   ├── InvalidBidException.java   ← Custom exception
│   │   │   │   ├── AuctionClosedException.java
│   │   │   │   └── AuctionNotFoundException.java
│   │   │   ├── handler/
│   │   │   │   └── BidHandler.java            ← Đã cập nhật throw exceptions
│   │   │   └── database/
│   │   │       └── DatabaseManager.java       ← Đã thêm busy_timeout
│   │   └── test/java/.../
│   │       └── handler/
│   │           ├── BidHandlerTest.java        ← 6 unit tests
│   │           └── UserHandlerTest.java       ← 10 unit tests
│   └── pom.xml                                ← Đã thêm surefire-plugin
└── Phase2-Documentation.md                    ← File này
```

---

## 6. Kết quả chạy tests

```
[INFO] Tests run: 16, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

- **BidHandlerTest:** 6/6 pass ✅
- **UserHandlerTest:** 10/10 pass ✅
- **Total:** 16/16 pass ✅
- **Build time:** ~5 seconds