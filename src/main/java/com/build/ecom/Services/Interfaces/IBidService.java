package com.build.ecom.Services.Interfaces;

import com.build.ecom.Models.Bidder.Bid;
import java.sql.SQLException;
import java.util.List;

public interface IBidService {
    boolean placeBid(int auctionId, int bidderId, double amount) throws SQLException;
    List<Bid> getBidsByBidder(int bidderId) throws SQLException;
    List<Bid> getBidsForAuction(int auctionId) throws SQLException;
    boolean registerAutoBid(int auctionId, int bidderId, double maxBid, double increment) throws SQLException;
}
