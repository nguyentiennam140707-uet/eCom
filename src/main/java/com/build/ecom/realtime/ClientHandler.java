package com.build.ecom.realtime;

import com.google.gson.Gson;

import java.io.*;
import java.net.Socket;

/**
 * Handles one connected client on a dedicated thread.
 *
 * <p>Reads newline-delimited JSON from the input stream, delegates
 * business logic to {@link AuctionServer}, and writes responses
 * or broadcasts back through the output stream.</p>
 */
public class ClientHandler implements Runnable {

    private final Socket socket;
    private final AuctionServer server;
    private final Gson gson = new Gson();
    private PrintWriter out;
    private final String clientId;

    public ClientHandler(Socket socket, AuctionServer server) {
        this.socket = socket;
        this.server = server;
        this.clientId = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
    }

    @Override
    public void run() {
        try (
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), "UTF-8"));
        ) {
            this.out = new PrintWriter(
                    new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);

            // Register this handler so broadcasts can reach it
            server.registerClient(clientId, this);
            System.out.println("✅ Client connected: " + clientId);

            // Notify all OTHER clients that someone joined
            server.broadcastExcept(
                new SocketMessage("CLIENT_CONNECTED")
                    .put("clientId", clientId)
                    .put("totalClients", String.valueOf(server.getClientCount())),
                clientId
            );

            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                try {
                    SocketMessage msg = gson.fromJson(line, SocketMessage.class);
                    handleMessage(msg);
                } catch (Exception e) {
                    sendError("Invalid JSON: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.out.println("⚠️  Client I/O error (" + clientId + "): " + e.getMessage());
        } finally {
            server.unregisterClient(clientId);
            System.out.println("❌ Client disconnected: " + clientId);
            try { socket.close(); } catch (IOException ignored) {}

            // Notify all remaining clients that someone left
            server.broadcast(
                new SocketMessage("CLIENT_DISCONNECTED")
                    .put("clientId", clientId)
                    .put("totalClients", String.valueOf(server.getClientCount()))
            );
        }
    }

    // ── Message routing ──────────────────────────────────────────────────────

    private void handleMessage(SocketMessage msg) {
        if (msg == null || msg.getAction() == null) {
            sendError("Missing 'action' field");
            return;
        }

        switch (msg.getAction().toUpperCase()) {
            case "PLACE_BID"           -> handlePlaceBid(msg);
            case "CLIENT_CONNECTED",
                 "CLIENT_DISCONNECTED" -> { /* server-originated events, ignore if sent by client */ }
            default                   -> sendError("Unknown action: " + msg.getAction());
        }
    }

    /**
     * Processes a PLACE_BID request.
     *
     * <p>Expected data keys: auctionId, bidderId, amount</p>
     *
     * <p>On success the server broadcasts UPDATE_PRICE to every connected
     * client so all UIs refresh in real-time.</p>
     */
    private void handlePlaceBid(SocketMessage msg) {
        int auctionId    = msg.getInt("auctionId");
        int bidderId     = msg.getInt("bidderId");
        double amount    = msg.getDouble("amount");

        if (auctionId == 0 || bidderId == 0 || amount <= 0) {
            sendError("PLACE_BID requires valid auctionId, bidderId, and amount");
            return;
        }

        try {
            boolean success = com.build.ecom.Services.BidService
                    .placeBid(auctionId, bidderId, amount);

            if (success) {
                // Confirm to the sender
                send(new SocketMessage("BID_ACCEPTED")
                        .put("auctionId", String.valueOf(auctionId))
                        .put("amount", String.valueOf(amount)));

                // Fetch the updated bid count for the broadcast
                int bidCount = com.build.ecom.Services.BidService
                        .getBidsForAuction(auctionId).size();

                // Broadcast price update to ALL clients (including sender)
                SocketMessage broadcast = new SocketMessage("UPDATE_PRICE")
                        .put("auctionId", String.valueOf(auctionId))
                        .put("currentPrice", String.valueOf(amount))
                        .put("bidCount", String.valueOf(bidCount))
                        .put("bidderId", String.valueOf(bidderId));

                server.broadcast(broadcast);
                System.out.println("📢 Broadcast UPDATE_PRICE → auction #"
                        + auctionId + "  price=" + amount + "  bids=" + bidCount);
            } else {
                send(new SocketMessage("BID_REJECTED")
                        .put("auctionId", String.valueOf(auctionId))
                        .put("reason", "Bid too low or auction ended"));
            }
        } catch (Exception e) {
            sendError("Server error while placing bid: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ── Output helpers ───────────────────────────────────────────────────────

    /**
     * Send a single {@link SocketMessage} to this client (thread-safe).
     */
    public void send(SocketMessage msg) {
        if (out != null) {
            synchronized (out) {
                out.println(gson.toJson(msg));
            }
        }
    }

    private void sendError(String detail) {
        send(new SocketMessage("ERROR").put("message", detail));
    }

    public String getClientId() {
        return clientId;
    }
}
