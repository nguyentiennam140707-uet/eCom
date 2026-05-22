package com.build.ecom.Services.Interfaces;

import com.build.ecom.Models.Seller.Auction;
import com.build.ecom.Models.Seller.Product;
import java.sql.SQLException;
import java.util.List;

public interface IProductService {
    List<Product> getAllProducts() throws SQLException;
    int createProduct(Product p) throws SQLException;
    int getProductCount() throws SQLException;
    
    List<Auction> getActiveAuctions() throws SQLException;
    List<Auction> getAuctionsBySellerAndStatus(int sellerId, String status) throws SQLException;
    List<Auction> getAllAuctions() throws SQLException;
    int createAuction(Auction a) throws SQLException;
    int getAuctionCount() throws SQLException;
    double getTotalRevenue() throws SQLException;
    Auction getAuctionById(int auctionId) throws SQLException;
}
