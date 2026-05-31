package com.build.ecom;

import com.build.ecom.Services.DatabaseService;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class DatabaseSeeder {

    public static void main(String[] args) {
        System.out.println("🌱 Starting database seeding...");
        
        // Phải chắc chắn là tạo xong đống bảng đã nhé
        DatabaseService.initializeDatabase();

        try (Connection conn = DatabaseService.getConnection()) {
            conn.setAutoCommit(false);

            try (Statement stmt = conn.createStatement()) {
                // Dọn sạch đống rác cũ đi cho nó đỡ đè/trùng dữ liệu
                stmt.execute("DELETE FROM bids");
                stmt.execute("DELETE FROM auctions");
                stmt.execute("DELETE FROM products");
                stmt.execute("DELETE FROM users WHERE email <> 'admin@ecom.vn'");
                System.out.println("🧹 Cleared old data (except default admin).");
            }

            // 1. Nhét đống tài khoản (Users) mẫu vào hệ thống
            String insertUserSql = "INSERT INTO users (name, email, password, role, status) VALUES (?, ?, ?, ?, 'ACTIVE')";
            int sellerId = 0;
            int bidder1Id = 0;
            int bidder2Id = 0;

            try (PreparedStatement ps = conn.prepareStatement(insertUserSql, Statement.RETURN_GENERATED_KEYS)) {
                // Acc bán hàng (Seller)
                ps.setString(1, "Nguyễn Văn Bán");
                ps.setString(2, "seller@ecom.vn");
                ps.setString(3, "123");
                ps.setString(4, "SELLER");
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) sellerId = rs.getInt(1); }

                // Acc đấu giá 1 (Bidder 1)
                ps.setString(1, "Trần Đấu Giá 1");
                ps.setString(2, "bidder1@ecom.vn");
                ps.setString(3, "123");
                ps.setString(4, "BIDDER");
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) bidder1Id = rs.getInt(1); }

                // Acc đấu giá 2 (Bidder 2)
                ps.setString(1, "Lê Đấu Giá 2");
                ps.setString(2, "bidder2@ecom.vn");
                ps.setString(3, "123");
                ps.setString(4, "BIDDER");
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) bidder2Id = rs.getInt(1); }
            }
            System.out.println("👤 Users inserted.");

            // 2. Bơm thêm vài món hàng (Products) demo cho sinh động
            String insertProductSql = "INSERT INTO products (name, description, category, condition, image_path, seller_id) VALUES (?, ?, ?, ?, ?, ?)";
            int p1Id = 0, p2Id = 0, p3Id = 0;

            try (PreparedStatement ps = conn.prepareStatement(insertProductSql, Statement.RETURN_GENERATED_KEYS)) {
                // Con hàng 1: iPhone 15
                ps.setString(1, "iPhone 15 Pro Max 256GB");
                ps.setString(2, "Hàng chính hãng VN/A nguyên seal chưa active.");
                ps.setString(3, "Điện tử");
                ps.setString(4, "Mới");
                ps.setString(5, "/Images/iphone15.png");
                ps.setInt(6, sellerId);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) p1Id = rs.getInt(1); }

                // Con hàng 2: Macbook
                ps.setString(1, "MacBook Pro M3 Max 36GB");
                ps.setString(2, "Như mới, sạc 10 lần, Apple Care dài hạn.");
                ps.setString(3, "Điện tử");
                ps.setString(4, "Lướt");
                ps.setString(5, "/Images/macbook.png");
                ps.setInt(6, sellerId);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) p2Id = rs.getInt(1); }

                // Con hàng 3: Keychron
                ps.setString(1, "Bàn phím cơ Custom Keychron Q1 Pro");
                ps.setString(2, "Full nhôm, switch Gateron Banana lực gõ đầm.");
                ps.setString(3, "Phụ kiện");
                ps.setString(4, "Mới");
                ps.setString(5, "/Images/keychron.png");
                ps.setInt(6, sellerId);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) p3Id = rs.getInt(1); }
            }
            System.out.println("📦 Products inserted.");

            // 3. Quăng hàng lên sàn đấu giá (Auctions)
            String insertAuctionSql = "INSERT INTO auctions (product_id, seller_id, starting_price, current_price, min_increment, buy_now_price, start_time, end_time, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'ACTIVE')";
            int a1Id = 0, a2Id = 0, a3Id = 0;
            
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            String startTime = LocalDateTime.now().minusHours(6).format(dtf);
            String endTime1 = LocalDateTime.now().plusDays(2).format(dtf);
            String endTime2 = LocalDateTime.now().plusDays(3).format(dtf);
            String endTime3 = LocalDateTime.now().plusDays(1).format(dtf);

            try (PreparedStatement ps = conn.prepareStatement(insertAuctionSql, Statement.RETURN_GENERATED_KEYS)) {
                // Đấu giá iPhone: khởi điểm 20 củ, hiện tại 22 củ
                ps.setInt(1, p1Id);
                ps.setInt(2, sellerId);
                ps.setDouble(3, 20000000.0);
                ps.setDouble(4, 22000000.0);
                ps.setDouble(5, 500000.0);
                ps.setDouble(6, 28000000.0);
                ps.setString(7, startTime);
                ps.setString(8, endTime1);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) a1Id = rs.getInt(1); }

                // Đấu giá Macbook: khởi điểm 40 củ, hiện tại 41 củ
                ps.setInt(1, p2Id);
                ps.setInt(2, sellerId);
                ps.setDouble(3, 40000000.0);
                ps.setDouble(4, 41000000.0);
                ps.setDouble(5, 500000.0);
                ps.setDouble(6, 50000000.0);
                ps.setString(7, startTime);
                ps.setString(8, endTime2);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) a2Id = rs.getInt(1); }

                // Đấu giá Keychron ghẻ: khởi điểm củ rưỡi, hiện tại củ rưỡi (vẫn ế chưa ai thèm bid)
                ps.setInt(1, p3Id);
                ps.setInt(2, sellerId);
                ps.setDouble(3, 1500000.0);
                ps.setDouble(4, 1500000.0);
                ps.setDouble(5, 100000.0);
                ps.setDouble(6, 2500000.0);
                ps.setString(7, startTime);
                ps.setString(8, endTime3);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) { if (rs.next()) a3Id = rs.getInt(1); }
            }
            System.out.println("🔨 Auctions inserted.");

            // 4. Bơm ít lịch sử đấu giá (Bids) cho nhìn nó uy tín, tấp nập
            String insertBidSql = "INSERT INTO bids (auction_id, bidder_id, amount, bid_time) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertBidSql)) {
                // Đua xe con iPhone 15
                // Phát bid sương sương lần 1
                ps.setInt(1, a1Id);
                ps.setInt(2, bidder1Id);
                ps.setDouble(3, 20500000.0);
                ps.setString(4, LocalDateTime.now().minusHours(5).format(dtf));
                ps.executeUpdate();

                // Nâng giá tí lần 2
                ps.setInt(1, a1Id);
                ps.setInt(2, bidder2Id);
                ps.setDouble(3, 21000000.0);
                ps.setString(4, LocalDateTime.now().minusHours(4).format(dtf));
                ps.executeUpdate();

                // Đè giá phát lần 3
                ps.setInt(1, a1Id);
                ps.setInt(2, bidder1Id);
                ps.setDouble(3, 21500000.0);
                ps.setString(4, LocalDateTime.now().minusHours(3).format(dtf));
                ps.executeUpdate();

                // Chốt hạ tạm thời lần 4
                ps.setInt(1, a1Id);
                ps.setInt(2, bidder2Id);
                ps.setDouble(3, 22000000.0);
                ps.setString(4, LocalDateTime.now().minusHours(2).format(dtf));
                ps.executeUpdate();

                // Đua xe con Macbook Pro
                // Bid phát đầu
                ps.setInt(1, a2Id);
                ps.setInt(2, bidder2Id);
                ps.setDouble(3, 40500000.0);
                ps.setString(4, LocalDateTime.now().minusHours(4).format(dtf));
                ps.executeUpdate();

                // Đập thêm tí tiền nữa
                ps.setInt(1, a2Id);
                ps.setInt(2, bidder1Id);
                ps.setDouble(3, 41000000.0);
                ps.setString(4, LocalDateTime.now().minusHours(2).format(dtf));
                ps.executeUpdate();
            }
            System.out.println("📈 Bids inserted.");

            conn.commit();
            System.out.println("🎉 Database seeding completed successfully!");

        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("❌ Database seeding failed.");
        }
    }
}
