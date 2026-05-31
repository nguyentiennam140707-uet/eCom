BID_SERVICE = r'''package com.build.ecom.Services;

import com.build.ecom.Models.Bidder.Bid;
import com.build.ecom.Services.Interfaces.IBidService;
import com.build.ecom.client.network.SocketClient;
import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SocketBidService implements IBidService {

    private final SocketClient socketClient = SocketClient.getInstance();
    private final ObjectMapper mapper = createMapper();

    private static ObjectMapper createMapper() {
        DateTimeFormatter formatter = new DateTimeFormatterBuilder()
                .appendOptional(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                .appendOptional(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))
                .appendOptional(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"))
                .toFormatter();

        JavaTimeModule module = new JavaTimeModule();
        module.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer2(formatter));
        return new ObjectMapper()
                .registerModule(module)
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    static class LocalDateTimeDeserializer2 extends StdDeserializer<LocalDateTime> {
        private final DateTimeFormatter formatter;
        LocalDateTimeDeserializer2(DateTimeFormatter formatter) {
            super(LocalDateTime.class);
            this.formatter = formatter;
        }
        @Override
        public LocalDateTime deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            String text = p.getText();
            if (text == null || text.isEmpty()) return null;
            try {
                return LocalDateTime.parse(text, formatter);
            } catch (Exception e) {
                return null;
            }
        }
    }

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
        if (response.isSuccess()) return true;
        throw new SQLException(response.getMessage());
    }
}
'''

PRODUCT_SERVICE = r'''package com.build.ecom.Services;

import com.build.ecom.Models.Seller.Auction;
import com.build.ecom.Models.Seller.Product;
import com.build.ecom.Services.Interfaces.IProductService;
import com.build.ecom.client.network.SocketClient;
import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SocketProductService implements IProductService {

    private final SocketClient socketClient = SocketClient.getInstance();
    private final ObjectMapper mapper = createMapper();

    private static ObjectMapper createMapper() {
        DateTimeFormatter formatter = new DateTimeFormatterBuilder()
                .appendOptional(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                .appendOptional(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))
                .appendOptional(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"))
                .toFormatter();

        JavaTimeModule module = new JavaTimeModule();
        module.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer2(formatter));
        return new ObjectMapper()
                .registerModule(module)
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    static class LocalDateTimeDeserializer2 extends StdDeserializer<LocalDateTime> {
        private final DateTimeFormatter formatter;
        LocalDateTimeDeserializer2(DateTimeFormatter formatter) {
            super(LocalDateTime.class);
            this.formatter = formatter;
        }
        @Override
        public LocalDateTime deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            String text = p.getText();
            if (text == null || text.isEmpty()) return null;
            try {
                return LocalDateTime.parse(text, formatter);
            } catch (Exception e) {
                return null;
            }
        }
    }

    @Override
    public List<Product> getAllProducts() throws SQLException {
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_PRODUCTS, null));
        if (response.isSuccess()) {
            return mapper.convertValue(response.getData(), new TypeReference<List<Product>>() {});
        }
        throw new SQLException(response.getMessage());
    }

    @Override
    public int createProduct(Product p) throws SQLException {
        Map<String, Object> data = new HashMap<>();
        data.put("name", p.getName());
        data.put("description", p.getDescription());
        data.put("category", p.getCategory());
        data.put("condition", p.getCondition());
        data.put("imagePath", p.getImagePath());
        data.put("sellerId", p.getSellerId());
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_CREATE_PRODUCT, data));
        if (response.isSuccess()) {
            Map<String, Object> resData = mapper.convertValue(response.getData(), new TypeReference<Map<String, Object>>() {});
            return ((Number) resData.get("productId")).intValue();
        }
        throw new SQLException(response.getMessage());
    }

    @Override
    public int getProductCount() throws SQLException {
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_STATS, null));
        if (response.isSuccess()) {
            Map<String, Object> stats = mapper.convertValue(response.getData(), new TypeReference<Map<String, Object>>() {});
            return ((Number) stats.get("productCount")).intValue();
        }
        throw new SQLException(response.getMessage());
    }

    @Override
    public List<Auction> getActiveAuctions() throws SQLException {
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_ACTIVE_AUCTIONS, null));
        if (response.isSuccess()) {
            return mapper.convertValue(response.getData(), new TypeReference<List<Auction>>() {});
        }
        throw new SQLException(response.getMessage());
    }

    @Override
    public List<Auction> getAuctionsBySellerAndStatus(int sellerId, String status) throws SQLException {
        Map<String, Object> data = new HashMap<>();
        data.put("sellerId", sellerId);
        data.put("status", status);
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_SELLER_AUCTIONS, data));
        if (response.isSuccess()) {
            return mapper.convertValue(response.getData(), new TypeReference<List<Auction>>() {});
        }
        throw new SQLException(response.getMessage());
    }

    @Override
    public List<Auction> getAllAuctions() throws SQLException {
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_AUCTIONS, null));
        if (response.isSuccess()) {
            return mapper.convertValue(response.getData(), new TypeReference<List<Auction>>() {});
        }
        throw new SQLException(response.getMessage());
    }

    @Override
    public int createAuction(Auction a) throws SQLException {
        Map<String, Object> data = new HashMap<>();
        data.put("productId", a.getProductId());
        data.put("sellerId", a.getSellerId());
        data.put("startingPrice", a.getStartingPrice());
        data.put("minIncrement", a.getMinBidIncrement());
        data.put("buyNowPrice", a.getBuyNowPrice());
        data.put("startTime", a.getStartTime() != null ? a.getStartTime().toString() : null);
        data.put("endTime", a.getEndTime() != null ? a.getEndTime().toString() : null);
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_CREATE_AUCTION, data));
        if (response.isSuccess()) {
            Map<String, Object> resData = mapper.convertValue(response.getData(), new TypeReference<Map<String, Object>>() {});
            return ((Number) resData.get("auctionId")).intValue();
        }
        throw new SQLException(response.getMessage());
    }

    @Override
    public int getAuctionCount() throws SQLException {
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_STATS, null));
        if (response.isSuccess()) {
            Map<String, Object> stats = mapper.convertValue(response.getData(), new TypeReference<Map<String, Object>>() {});
            return ((Number) stats.get("auctionCount")).intValue();
        }
        throw new SQLException(response.getMessage());
    }

    @Override
    public double getTotalRevenue() throws SQLException {
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_STATS, null));
        if (response.isSuccess()) {
            Map<String, Object> stats = mapper.convertValue(response.getData(), new TypeReference<Map<String, Object>>() {});
            return ((Number) stats.get("totalRevenue")).doubleValue();
        }
        throw new SQLException(response.getMessage());
    }

    @Override
    public Auction getAuctionById(int auctionId) throws SQLException {
        Map<String, Object> data = new HashMap<>();
        data.put("auctionId", auctionId);
        Response response = socketClient.sendRequest(new Request(ServerConstants.ACTION_GET_AUCTION_BY_ID, data));
        if (response.isSuccess()) {
            return mapper.convertValue(response.getData(), Auction.class);
        }
        throw new SQLException(response.getMessage());
    }
}
'''

import os
base = r'd:\GitHub\eCom\src\main\java\com\build\ecom\Services'
with open(os.path.join(base, 'SocketBidService.java'), 'w', encoding='utf-8') as f:
    f.write(BID_SERVICE)
print('OK: SocketBidService.java')
with open(os.path.join(base, 'SocketProductService.java'), 'w', encoding='utf-8') as f:
    f.write(PRODUCT_SERVICE)
print('OK: SocketProductService.java')