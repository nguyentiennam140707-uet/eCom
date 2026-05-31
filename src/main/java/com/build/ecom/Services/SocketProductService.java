package com.build.ecom.Services;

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
                .appendOptional(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.S"))
                .appendOptional(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.S"))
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
        java.time.format.DateTimeFormatter dtFmt = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        data.put("startTime", a.getStartTime() != null ? a.getStartTime().format(dtFmt) : null);
        data.put("endTime", a.getEndTime() != null ? a.getEndTime().format(dtFmt) : null);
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
