content = r'''package com.build.ecom.Services;

import com.build.ecom.Models.Bidder.Bid;
import com.build.ecom.Services.Interfaces.IBidService;
import com.build.ecom.client.network.SocketClient;
import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SocketBidService implements IBidService {

    private final SocketClient socketClient = SocketClient.getInstance();
    private final ObjectMapper mapper = createMapper();

    private static ObjectMapper createMapper() {
        JavaTimeModule module = new JavaTimeModule();
        module.addDeserializer(LocalDateTime.class,
                new LocalDateTimeDeserializer(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return new ObjectMapper()
                .registerModule(module)
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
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

path = r'd:\GitHub\eCom\src\main\java\com\build\ecom\Services\SocketBidService.java'
with open(path, 'w', encoding='utf-8') as f:
    f.write(content)
print('OK: SocketBidService.java written')