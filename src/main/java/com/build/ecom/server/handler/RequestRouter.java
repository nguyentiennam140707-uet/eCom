package com.build.ecom.server.handler;

import com.build.ecom.common.constant.ServerConstants;
import com.build.ecom.common.dto.Request;
import com.build.ecom.common.dto.Response;
import com.build.ecom.server.network.ClientConnectionManager;
import com.build.ecom.server.network.ClientSession;

/**
 * Router: phân phối request tới handler phù hợp dựa trên action.
 * Áp dụng Strategy pattern: mỗi action có một handler riêng.
 */
public class RequestRouter {

    private final UserHandler userHandler = new UserHandler();
    private final ProductHandler productHandler = new ProductHandler();
    private final BidHandler bidHandler = new BidHandler();
    private final AuctionHandler auctionHandler = new AuctionHandler();
    private final AutoBidHandler autoBidHandler = new AutoBidHandler();
    private final WalletHandler walletHandler = new WalletHandler();

    /**
     * Xử lý request và trả về response.
     */
    public Response route(Request request, ClientSession session) {
        String action = request.getAction();
        if (action == null) {
            return Response.error("Missing action");
        }

        System.out.println("[ROUTER] " + session.getClientId() + " → " + action);

        // Check maintenance mode
        if (UserHandler.isMaintenanceActive()) {
            boolean isAdmin = "ADMIN".equals(session.getUserRole());
            boolean isLoginAdmin = ServerConstants.ACTION_LOGIN.equals(action) && request.getData() != null && "ADMIN".equalsIgnoreCase((String) request.getData().get("role"));
            boolean isMaintenanceAction = "SAVE_SYSTEM_CONFIGS".equals(action) || "GET_SYSTEM_CONFIGS".equals(action);
            
            if (!isAdmin && !isLoginAdmin && !isMaintenanceAction) {
                return Response.error("MAINTENANCE:" + UserHandler.getMaintenanceEndTime());
            }
        }

        try {
            return switch (action) {
                // ── Auth ──
                case ServerConstants.ACTION_LOGIN    -> userHandler.login(request, session);
                case ServerConstants.ACTION_REGISTER -> userHandler.register(request, session);
                case "GET_SYSTEM_CONFIGS"            -> userHandler.getSystemConfigs(request);
                case "SAVE_SYSTEM_CONFIGS"           -> userHandler.saveSystemConfigs(request);

                // ── Users (Admin) ──
                case ServerConstants.ACTION_GET_USERS    -> userHandler.getAllUsers(request);
                case ServerConstants.ACTION_UPDATE_USER  -> userHandler.updateUserStatus(request);
                case ServerConstants.ACTION_DELETE_USER  -> userHandler.deleteUser(request);

                // ── Products ──
                case ServerConstants.ACTION_GET_PRODUCTS    -> productHandler.getAllProducts(request);
                case ServerConstants.ACTION_CREATE_PRODUCT  -> productHandler.createProduct(request);

                // ── Auctions ──
                case ServerConstants.ACTION_GET_AUCTIONS        -> auctionHandler.getAllAuctions(request);
                case ServerConstants.ACTION_GET_ACTIVE_AUCTIONS -> auctionHandler.getActiveAuctions(request);
                case ServerConstants.ACTION_GET_AUCTION_BY_ID   -> auctionHandler.getAuctionById(request);
                case ServerConstants.ACTION_CREATE_AUCTION      -> auctionHandler.createAuction(request);
                case ServerConstants.ACTION_GET_SELLER_AUCTIONS -> auctionHandler.getSellerAuctions(request);

                // ── Bids ──
                case ServerConstants.ACTION_PLACE_BID       -> bidHandler.placeBid(request, session);
                case ServerConstants.ACTION_GET_BIDS_BIDDER -> bidHandler.getBidsByBidder(request);
                case ServerConstants.ACTION_GET_BIDS_AUCTION -> bidHandler.getBidsForAuction(request);

                // ── Auto-Bidding ──
                case ServerConstants.ACTION_REGISTER_AUTO_BID -> autoBidHandler.registerAutoBid(request);

                // ── Wallet ──
                case ServerConstants.ACTION_GET_WALLET         -> walletHandler.getWallet(request);
                case ServerConstants.ACTION_DEPOSIT            -> walletHandler.deposit(request);
                case ServerConstants.ACTION_GET_WALLET_HISTORY -> walletHandler.getWalletHistory(request);
                case ServerConstants.ACTION_GET_SELLER_REVENUE -> walletHandler.getSellerRevenue(request);

                // ── Stats ──
                case ServerConstants.ACTION_GET_STATS -> auctionHandler.getStats(request);

                // ── Auction Viewer (subscribe/unsubscribe) ──
                case ServerConstants.ACTION_VIEW_AUCTION -> {
                    int auctionId = ((Number) request.getData().get("auctionId")).intValue();
                    ClientConnectionManager.getInstance().addAuctionViewer(auctionId, session.getClientId());
                    yield Response.ok("Subscribed to auction " + auctionId);
                }
                case ServerConstants.ACTION_LEAVE_AUCTION -> {
                    int auctionId = ((Number) request.getData().get("auctionId")).intValue();
                    ClientConnectionManager.getInstance().removeAuctionViewer(auctionId, session.getClientId());
                    yield Response.ok("Unsubscribed from auction " + auctionId);
                }

                // ── Unknown ──
                default -> Response.error("Unknown action: " + action);
            };
        } catch (Exception e) {
            System.err.println("[ROUTER] Error handling " + action + ": " + e.getMessage());
            e.printStackTrace();
            return Response.error("Server error: " + e.getMessage());
        }
    }
}