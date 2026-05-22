package com.build.ecom.Services;

import com.build.ecom.realtime.SocketMessage;
import com.google.gson.Gson;
import javafx.application.Platform;

import java.io.*;
import java.net.Socket;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Client-side singleton that maintains a persistent TCP connection
 * to the {@link com.build.ecom.realtime.AuctionServer}.
 *
 * <h2>Usage</h2>
 * <pre>{@code
 *   // 1. Connect (call once at app startup)
 *   SocketService.getInstance().connect();
 *
 *   // 2. Register a listener in any controller
 *   SocketService.getInstance().addPriceUpdateListener((auctionId, price, bidCount) -> {
 *       // already on the FX thread — update labels directly
 *       priceLabel.setText(formatVnd(price));
 *   });
 *
 *   // 3. Send a bid
 *   SocketService.getInstance().sendPlaceBid(auctionId, bidderId, amount);
 *
 *   // 4. Disconnect (call on app shutdown)
 *   SocketService.getInstance().disconnect();
 * }</pre>
 */
public class SocketService {

    // ── Singleton ────────────────────────────────────────────────────────────

    private static volatile SocketService instance;

    public static SocketService getInstance() {
        if (instance == null) {
            synchronized (SocketService.class) {
                if (instance == null) {
                    instance = new SocketService();
                }
            }
        }
        return instance;
    }

    private SocketService() {}

    // ── Configuration ────────────────────────────────────────────────────────

    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 8080;
    private static final int MAX_RECONNECT_ATTEMPTS = 5;
    private static final long RECONNECT_BASE_DELAY_MS = 1000;

    // ── Connection state ─────────────────────────────────────────────────────

    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private Thread listenerThread;
    private final Gson gson = new Gson();
    private volatile boolean connected = false;
    private volatile boolean shouldReconnect = true;

    // ── Listener registry ────────────────────────────────────────────────────

    /**
     * Callback interface for real-time price updates.
     * Implementations are always invoked on the JavaFX Application Thread.
     */
    @FunctionalInterface
    public interface PriceUpdateListener {
        void onPriceUpdate(int auctionId, double currentPrice, int bidCount);
    }

    /**
     * Callback interface for bid result acknowledgements.
     * Implementations are always invoked on the JavaFX Application Thread.
     */
    @FunctionalInterface
    public interface BidResultListener {
        void onBidResult(boolean accepted, int auctionId, String reason);
    }

    /**
     * Callback interface for client connection count changes.
     * Implementations are always invoked on the JavaFX Application Thread.
     */
    @FunctionalInterface
    public interface ClientCountListener {
        void onClientCountChanged(String action, String clientId, int totalClients);
    }

    private final List<PriceUpdateListener>  priceListeners      = new CopyOnWriteArrayList<>();
    private final List<BidResultListener>    bidResultListeners  = new CopyOnWriteArrayList<>();
    private final List<ClientCountListener>  clientCountListeners = new CopyOnWriteArrayList<>();

    // ── Public API: listeners ────────────────────────────────────────────────

    public void addPriceUpdateListener(PriceUpdateListener listener) {
        priceListeners.add(listener);
    }

    public void removePriceUpdateListener(PriceUpdateListener listener) {
        priceListeners.remove(listener);
    }

    public void addBidResultListener(BidResultListener listener) {
        bidResultListeners.add(listener);
    }

    public void removeBidResultListener(BidResultListener listener) {
        bidResultListeners.remove(listener);
    }

    public void addClientCountListener(ClientCountListener listener) {
        clientCountListeners.add(listener);
    }

    public void removeClientCountListener(ClientCountListener listener) {
        clientCountListeners.remove(listener);
    }

    /** Remove all registered listeners (useful on logout / view teardown). */
    public void clearAllListeners() {
        priceListeners.clear();
        bidResultListeners.clear();
        clientCountListeners.clear();
    }

    // ── Public API: connection ───────────────────────────────────────────────

    /**
     * Opens a TCP connection to the auction server and starts the
     * background listener thread. Safe to call multiple times — subsequent
     * calls are no-ops if already connected.
     */
    public void connect() {
        connect(DEFAULT_HOST, DEFAULT_PORT);
    }

    public void connect(String host, int port) {
        if (connected) {
            System.out.println("⚠️  SocketService: already connected.");
            return;
        }
        shouldReconnect = true;

        listenerThread = new Thread(() -> connectWithRetry(host, port), "SocketService-Listener");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    /**
     * Gracefully closes the connection and stops the listener thread.
     */
    public void disconnect() {
        shouldReconnect = false;
        connected = false;
        closeResources();
        System.out.println("🔌 SocketService: disconnected.");
    }

    public boolean isConnected() {
        return connected;
    }

    // ── Public API: send messages ────────────────────────────────────────────

    /**
     * Sends a PLACE_BID action to the server.
     *
     * @param auctionId the auction to bid on
     * @param bidderId  the authenticated user's ID
     * @param amount    the bid amount
     */
    public void sendPlaceBid(int auctionId, int bidderId, double amount) {
        SocketMessage msg = new SocketMessage("PLACE_BID");
        msg.put("auctionId", String.valueOf(auctionId));
        msg.put("bidderId", String.valueOf(bidderId));
        msg.put("amount", String.valueOf(amount));
        send(msg);
    }

    /**
     * Sends an arbitrary {@link SocketMessage} to the server.
     */
    public void send(SocketMessage msg) {
        if (!connected || out == null) {
            System.err.println("⚠️  SocketService: cannot send — not connected.");
            return;
        }
        synchronized (out) {
            out.println(gson.toJson(msg));
        }
    }

    // ── Connection internals ─────────────────────────────────────────────────

    private void connectWithRetry(String host, int port) {
        int attempt = 0;

        while (shouldReconnect && attempt < MAX_RECONNECT_ATTEMPTS) {
            attempt++;
            try {
                System.out.println("🔄 SocketService: connecting to "
                        + host + ":" + port + " (attempt " + attempt + ")...");

                socket = new Socket(host, port);
                out = new PrintWriter(
                        new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
                in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), "UTF-8"));

                connected = true;
                attempt = 0; // reset on success
                System.out.println("✅ SocketService: connected to server.");

                // Enter the blocking read loop
                listenLoop();

            } catch (IOException e) {
                System.err.println("❌ SocketService: connection failed — " + e.getMessage());
                closeResources();
            }

            // If we reach here the connection was lost
            connected = false;
            if (shouldReconnect && attempt < MAX_RECONNECT_ATTEMPTS) {
                long delay = RECONNECT_BASE_DELAY_MS * (1L << Math.min(attempt, 4));
                System.out.println("⏳ SocketService: retrying in " + delay + "ms...");
                try { Thread.sleep(delay); } catch (InterruptedException ignored) { break; }
            }
        }

        if (attempt >= MAX_RECONNECT_ATTEMPTS) {
            System.err.println("🛑 SocketService: max reconnect attempts reached. Giving up.");
        }
    }

    /**
     * Blocking loop that reads one JSON line at a time from the server
     * and dispatches each message to the appropriate handler.
     */
    private void listenLoop() {
        try {
            String line;
            while (connected && (line = in.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                try {
                    SocketMessage msg = gson.fromJson(line, SocketMessage.class);
                    dispatch(msg);
                } catch (Exception e) {
                    System.err.println("⚠️  SocketService: bad message — " + e.getMessage());
                }
            }
        } catch (IOException e) {
            if (connected) {
                System.err.println("⚠️  SocketService: read error — " + e.getMessage());
            }
        }
    }

    // ── Dispatching ──────────────────────────────────────────────────────────

    private void dispatch(SocketMessage msg) {
        if (msg == null || msg.getAction() == null) return;

        switch (msg.getAction().toUpperCase()) {
            case "UPDATE_PRICE"       -> handleUpdatePrice(msg);
            case "BID_ACCEPTED"       -> handleBidResult(msg, true);
            case "BID_REJECTED"       -> handleBidResult(msg, false);
            case "CLIENT_CONNECTED"   -> handleClientCount(msg, "CLIENT_CONNECTED");
            case "CLIENT_DISCONNECTED" -> handleClientCount(msg, "CLIENT_DISCONNECTED");
            case "ERROR"              -> handleServerError(msg);
            default -> System.out.println("📩 SocketService: unhandled action — " + msg.getAction());
        }
    }

    /**
     * Dispatches UPDATE_PRICE to all registered {@link PriceUpdateListener}s
     * on the JavaFX Application Thread.
     */
    private void handleUpdatePrice(SocketMessage msg) {
        int auctionId      = msg.getInt("auctionId");
        double currentPrice = msg.getDouble("currentPrice");
        int bidCount        = msg.getInt("bidCount");

        Platform.runLater(() -> {
            for (PriceUpdateListener listener : priceListeners) {
                try {
                    listener.onPriceUpdate(auctionId, currentPrice, bidCount);
                } catch (Exception e) {
                    System.err.println("⚠️  PriceUpdateListener error: " + e.getMessage());
                }
            }
        });
    }

    private void handleBidResult(SocketMessage msg, boolean accepted) {
        int auctionId = msg.getInt("auctionId");
        String reason = accepted ? null : msg.get("reason");

        Platform.runLater(() -> {
            for (BidResultListener listener : bidResultListeners) {
                try {
                    listener.onBidResult(accepted, auctionId, reason);
                } catch (Exception e) {
                    System.err.println("⚠️  BidResultListener error: " + e.getMessage());
                }
            }
        });
    }

    private void handleClientCount(SocketMessage msg, String action) {
        String clientId    = msg.get("clientId");
        int    totalClients = msg.getInt("totalClients");
        System.out.println("👥 " + action + " — total: " + totalClients);

        Platform.runLater(() -> {
            for (ClientCountListener listener : clientCountListeners) {
                try {
                    listener.onClientCountChanged(action, clientId, totalClients);
                } catch (Exception e) {
                    System.err.println("⚠️  ClientCountListener error: " + e.getMessage());
                }
            }
        });
    }

    private void handleServerError(SocketMessage msg) {
        String detail = msg.get("message");
        System.err.println("🚨 Server error: " + detail);
    }

    // ── Resource cleanup ─────────────────────────────────────────────────────

    private void closeResources() {
        try { if (in != null)     in.close();     } catch (IOException ignored) {}
        try { if (out != null)    out.close();     } catch (Exception ignored) {}
        try { if (socket != null) socket.close();  } catch (IOException ignored) {}
        in = null;
        out = null;
        socket = null;
    }
}
