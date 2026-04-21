# Phân chia công việc

| Thành viên | Frontend (UI) | Backend (Service) | File chính |
|------------|--------------|------------------|-----------|
| Trần Đức Kiên | - Bidder Home <br> - History <br> - Checkout | - BidService <br> + placeBid() <br> + kiểm tra giá | - Bidder.fxml <br> - BidderController.java |
| Nguyễn Đức Tiến | - Create Auction <br> - List <br> - Order | - ProductService <br> - AuctionService <br> + tạo auction <br> + trạng thái | - Seller.fxml <br> - SellerController.java |
| Nguyễn Tiến Nam | - Login <br> - Main Layout <br> - Chuyển role | - UserService <br> + login/register <br> + phân quyền <br> - Navigation | - Login.fxml <br> - MainLayout.fxml |
| Phạm Đức Minh | - Dashboard <br> - Danh sách account <br> - Danh sách admin | - AdminService <br> + quản lý user <br> + thống kê | - Admin.fxml <br> - AdminController.java |