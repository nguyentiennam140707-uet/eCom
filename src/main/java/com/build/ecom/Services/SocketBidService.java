package com.build.ecom.Services;

import com.build.ecom.Models.Bidder.Bid;
import com.build.ecom.Services.Interfaces.IBidService;
import com.build.ecom.client.network.SocketClient;
import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SocketBidService implements IBidService {

    private final SocketClient socketClient = SocketClient.getInstance();
    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Override
    public boolean placeBid(int auctionId, int bidderId, double amount) throws SQLException {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", auctionId);
        data.put("bidderId", bidderId);
        data.put("amount", amount);
        
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_PLACE_BID, data));
        return response.isSuccess();
    }

    @Override
    public List<Bid> getBidsByBidder(int bidderId) throws SQLException {
        Map<String, Object> data = new HashMap<>();
        data.put("bidderId", bidderId);
        
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_BIDS_BIDDER, data));
        if (response.isSuccess()) {
            return mapper.convertValue(response.getData(), new TypeReference<List<Bid>>() {});
        }
        throw new SQLException(response.getMessage());
    }

    @Override
    public List<Bid> getBidsForAuction(int auctionId) throws SQLException {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", auctionId);
        
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_BIDS_AUCTION, data));
        if (response.isSuccess()) {
            return mapper.convertValue(response.getData(), new TypeReference<List<Bid>>() {});
        }
        throw new SQLException(response.getMessage());
    }

    @Override
    public boolean registerAutoBid(int auctionId, int bidderId, double maxBid, double increment) throws SQLException {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", auctionId);
        data.put("bidderId", bidderId);
        data.put("maxBid", maxBid);
        data.put("increment", increment);
        
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_REGISTER_AUTO_BID, data));
        if (response.isSuccess()) {
            return true;
        }
        throw new SQLException(response.getMessage());
    }
}
